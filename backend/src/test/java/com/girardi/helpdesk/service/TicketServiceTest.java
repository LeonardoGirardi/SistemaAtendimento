package com.girardi.helpdesk.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.girardi.helpdesk.domain.Interaction;
import com.girardi.helpdesk.domain.Ticket;
import com.girardi.helpdesk.domain.User;
import com.girardi.helpdesk.domain.enums.AccountType;
import com.girardi.helpdesk.domain.enums.InteractionStatus;
import com.girardi.helpdesk.domain.enums.TicketStatus;
import com.girardi.helpdesk.exception.BusinessException;
import com.girardi.helpdesk.exception.ResourceNotFoundException;
import com.girardi.helpdesk.exception.UnauthorizedAccessException;
import com.girardi.helpdesk.repository.AttachmentRepository;
import com.girardi.helpdesk.repository.InteractionRepository;
import com.girardi.helpdesk.repository.TicketRepository;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.junit.jupiter.api.extension.ExtendWith;

/**
 * Rules of the ticket lifecycle, isolated from the database.
 *
 * <p>These are only possible because the service takes its collaborators by
 * constructor; the desktop version instantiated its DAOs with {@code new}.
 */
@ExtendWith(MockitoExtension.class)
class TicketServiceTest {

    @Mock private TicketRepository ticketRepository;
    @Mock private InteractionRepository interactionRepository;
    @Mock private AttachmentRepository attachmentRepository;

    @InjectMocks private TicketService ticketService;

    private User client;
    private User otherClient;
    private User agent;

    @BeforeEach
    void setUp() {
        client = user("alice", AccountType.CLIENT);
        otherClient = user("bob", AccountType.CLIENT);
        agent = user("admin", AccountType.ADMIN);
    }

    private static User user(String username, AccountType type) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setUsername(username);
        user.setAccountType(type);
        user.setActive(true);
        return user;
    }

    private Ticket ticket(User owner, TicketStatus status) {
        Ticket ticket = new Ticket();
        ticket.setId(UUID.randomUUID());
        ticket.setSubject("Printer offline");
        ticket.setDescription("It stopped responding");
        ticket.setStatus(status);
        ticket.setCreatedBy(owner);
        return ticket;
    }

    @Nested
    @DisplayName("creating a ticket")
    class Creating {

        @Test
        @DisplayName("always starts in OPEN regardless of what the caller passes")
        void startsOpen() {
            when(ticketRepository.save(any(Ticket.class))).thenAnswer(i -> i.getArgument(0));

            Ticket created = ticketService.create("  Printer offline  ", "  It stopped responding  ", client);

            assertThat(created.getStatus()).isEqualTo(TicketStatus.OPEN);
            assertThat(created.getCreatedBy()).isEqualTo(client);
            assertThat(created.getSubject()).isEqualTo("Printer offline");
            assertThat(created.getDescription()).isEqualTo("It stopped responding");
        }
    }

    @Nested
    @DisplayName("ownership")
    class Ownership {

        @Test
        @DisplayName("a client cannot read a ticket opened by someone else")
        void clientCannotReadForeignTicket() {
            Ticket foreign = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(foreign.getId())).thenReturn(Optional.of(foreign));

            assertThatThrownBy(() -> ticketService.findAccessible(foreign.getId(), otherClient))
                    .isInstanceOf(UnauthorizedAccessException.class);
        }

        @Test
        @DisplayName("an agent can read any ticket")
        void agentReadsAnyTicket() {
            Ticket owned = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(owned.getId())).thenReturn(Optional.of(owned));

            assertThatCode(() -> ticketService.findAccessible(owned.getId(), agent)).doesNotThrowAnyException();
        }

        @Test
        @DisplayName("an unknown id is reported as not found, not as forbidden")
        void unknownIdIsNotFound() {
            UUID missing = UUID.randomUUID();
            when(ticketRepository.findByIdWithUsers(missing)).thenReturn(Optional.empty());

            assertThatThrownBy(() -> ticketService.findAccessible(missing, agent))
                    .isInstanceOf(ResourceNotFoundException.class);
        }

        @Test
        @DisplayName("an agent sees every ticket, a client only their own")
        void listsAreScopedByRole() {
            when(ticketRepository.findAllWithUsers()).thenReturn(List.of());
            ticketService.findVisibleTo(agent, Set.of());
            verify(ticketRepository).findAllWithUsers();

            when(ticketRepository.findByCreatedById(client.getId())).thenReturn(List.of());
            ticketService.findVisibleTo(client, Set.of());
            verify(ticketRepository).findByCreatedById(client.getId());
        }
    }

    @Nested
    @DisplayName("the conversation thread")
    class Thread {

        @ParameterizedTest
        @EnumSource(value = TicketStatus.class, names = {"CLOSED", "CANCELLED"})
        @DisplayName("a terminal ticket accepts no further messages")
        void terminalTicketRejectsInteraction(TicketStatus terminal) {
            Ticket closed = ticket(client, terminal);
            when(ticketRepository.findByIdWithUsers(closed.getId())).thenReturn(Optional.of(closed));

            assertThatThrownBy(() -> ticketService.addInteraction(closed.getId(), "anything", client))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining(terminal.name());

            verify(interactionRepository, never()).save(any());
        }

        @ParameterizedTest
        @EnumSource(value = TicketStatus.class, names = {"OPEN", "IN_PROGRESS"})
        @DisplayName("an active ticket accepts a message, stored as SENT")
        void activeTicketAcceptsInteraction(TicketStatus active) {
            Ticket open = ticket(client, active);
            when(ticketRepository.findByIdWithUsers(open.getId())).thenReturn(Optional.of(open));
            when(interactionRepository.save(any(Interaction.class))).thenAnswer(i -> i.getArgument(0));

            Interaction saved = ticketService.addInteraction(open.getId(), "  the panel shows E04  ", client);

            assertThat(saved.getStatus()).isEqualTo(InteractionStatus.SENT);
            assertThat(saved.getMessage()).isEqualTo("the panel shows E04");
            assertThat(saved.getSentByUser()).isEqualTo(client);
        }

        @Test
        @DisplayName("an agent's first reply claims the ticket and moves it to IN_PROGRESS")
        void agentReplyClaimsAndAdvances() {
            Ticket open = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(open.getId())).thenReturn(Optional.of(open));
            when(interactionRepository.save(any(Interaction.class))).thenAnswer(i -> i.getArgument(0));

            ticketService.addInteraction(open.getId(), "Looking into it", agent);

            assertThat(open.getStatus()).isEqualTo(TicketStatus.IN_PROGRESS);
            assertThat(open.getSupportUser()).isEqualTo(agent);
        }

        @Test
        @DisplayName("a client's reply never changes the status or the assignee")
        void clientReplyLeavesStatusAlone() {
            Ticket open = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(open.getId())).thenReturn(Optional.of(open));
            when(interactionRepository.save(any(Interaction.class))).thenAnswer(i -> i.getArgument(0));

            ticketService.addInteraction(open.getId(), "Any update?", client);

            assertThat(open.getStatus()).isEqualTo(TicketStatus.OPEN);
            assertThat(open.getSupportUser()).isNull();
        }

        @Test
        @DisplayName("a client cannot post to a ticket they do not own")
        void foreignClientCannotPost() {
            Ticket owned = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(owned.getId())).thenReturn(Optional.of(owned));

            assertThatThrownBy(() -> ticketService.addInteraction(owned.getId(), "hello", otherClient))
                    .isInstanceOf(UnauthorizedAccessException.class);
            verify(interactionRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("status transitions")
    class Transitions {

        @Test
        @DisplayName("a client cannot change a status, even on their own ticket")
        void clientCannotChangeStatus() {
            Ticket owned = ticket(client, TicketStatus.OPEN);

            assertThatThrownBy(() -> ticketService.updateStatus(owned.getId(), TicketStatus.CLOSED, client))
                    .isInstanceOf(UnauthorizedAccessException.class);
            verify(ticketRepository, never()).findByIdWithUsers(any());
        }

        @Test
        @DisplayName("an agent closing a ticket records who did it and claims it")
        void agentClosesTicket() {
            Ticket open = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(open.getId())).thenReturn(Optional.of(open));

            Ticket updated = ticketService.updateStatus(open.getId(), TicketStatus.CLOSED, agent);

            assertThat(updated.getStatus()).isEqualTo(TicketStatus.CLOSED);
            assertThat(updated.getUpdatedBy()).isEqualTo(agent.getId());
            assertThat(updated.getSupportUser()).isEqualTo(agent);
        }
    }

    @Nested
    @DisplayName("attachments")
    class Attachments {

        @Test
        @DisplayName("an oversized file is refused")
        void oversizedFileRefused() {
            Ticket open = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(open.getId())).thenReturn(Optional.of(open));
            byte[] tooBig = new byte[10 * 1024 * 1024 + 1];

            assertThatThrownBy(() ->
                            ticketService.addAttachment(open.getId(), "big.pdf", "application/pdf", tooBig, client))
                    .isInstanceOf(BusinessException.class)
                    .hasMessageContaining("10 MB");
        }

        @Test
        @DisplayName("an empty file is refused")
        void emptyFileRefused() {
            Ticket open = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(open.getId())).thenReturn(Optional.of(open));

            assertThatThrownBy(() ->
                            ticketService.addAttachment(open.getId(), "empty.pdf", "application/pdf", new byte[0], client))
                    .isInstanceOf(BusinessException.class);
        }

        @Test
        @DisplayName("a path-traversing filename is reduced to its base name")
        void filenameIsSanitized() {
            Ticket open = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(open.getId())).thenReturn(Optional.of(open));
            when(attachmentRepository.save(any())).thenAnswer(i -> i.getArgument(0));

            var saved = ticketService.addAttachment(
                    open.getId(), "../../../etc/passwd", "text/plain", new byte[] {1, 2, 3}, client);

            assertThat(saved.getFilename()).isEqualTo("passwd");
            assertThat(saved.getSizeBytes()).isEqualTo(3);
        }

        @Test
        @DisplayName("a missing content type falls back to octet-stream")
        void contentTypeDefaulted() {
            Ticket open = ticket(client, TicketStatus.OPEN);
            when(ticketRepository.findByIdWithUsers(open.getId())).thenReturn(Optional.of(open));
            ArgumentCaptor<com.girardi.helpdesk.domain.Attachment> captor =
                    ArgumentCaptor.forClass(com.girardi.helpdesk.domain.Attachment.class);
            when(attachmentRepository.save(captor.capture())).thenAnswer(i -> i.getArgument(0));

            ticketService.addAttachment(open.getId(), "notes", null, new byte[] {9}, client);

            assertThat(captor.getValue().getContentType()).isEqualTo("application/octet-stream");
        }

        @Test
        @DisplayName("a terminal ticket accepts no new files")
        void terminalTicketRejectsAttachment() {
            Ticket closed = ticket(client, TicketStatus.CLOSED);
            when(ticketRepository.findByIdWithUsers(closed.getId())).thenReturn(Optional.of(closed));

            assertThatThrownBy(() ->
                            ticketService.addAttachment(closed.getId(), "a.pdf", "application/pdf", new byte[] {1}, client))
                    .isInstanceOf(BusinessException.class);
        }
    }
}
