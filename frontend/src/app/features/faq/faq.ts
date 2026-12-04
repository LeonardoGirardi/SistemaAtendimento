import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { AuthService } from '../../core/auth.service';
import { FaqService } from '../../core/faq.service';
import { Faq } from '../../core/models';
import { errorMessage } from '../../core/error-message';

/** Clients read; agents also get the authoring form. */
@Component({
  selector: 'app-faq',
  imports: [FormsModule],
  template: `
    <h1>Perguntas frequentes</h1>
    <p class="muted">
      {{
        auth.isAdmin()
          ? 'Publique respostas para dúvidas comuns.'
          : 'Talvez sua dúvida já esteja aqui.'
      }}
    </p>

    @if (error()) {
      <div class="alert alert-error">{{ error() }}</div>
    }

    @if (auth.isAdmin()) {
      <form class="card compose" (ngSubmit)="create()">
        <h2>Nova pergunta</h2>
        <div class="field">
          <label for="question">Pergunta</label>
          <input
            id="question"
            name="question"
            [(ngModel)]="question"
            minlength="5"
            maxlength="300"
            required
          />
        </div>
        <div class="field">
          <label for="answer">Resposta</label>
          <textarea
            id="answer"
            name="answer"
            [(ngModel)]="answer"
            minlength="5"
            maxlength="5000"
            required
          ></textarea>
        </div>
        <div class="actions">
          <button
            class="btn btn-primary"
            type="submit"
            [disabled]="saving() || !question.trim() || !answer.trim()"
          >
            @if (saving()) {
              <span class="spinner"></span>
            } @else {
              Publicar
            }
          </button>
        </div>
      </form>
    }

    @if (loading()) {
      <p class="muted">Carregando…</p>
    } @else if (faqs().length === 0) {
      <div class="card empty">Nenhuma pergunta publicada ainda.</div>
    } @else {
      <ul class="list">
        @for (f of faqs(); track f.id) {
          <li class="card item">
            <button class="question" type="button" (click)="toggle(f.id)">
              <span>{{ f.question }}</span>
              <span class="chevron" [class.open]="isOpen(f.id)">⌄</span>
            </button>
            @if (isOpen(f.id)) {
              <p class="answer">{{ f.answer }}</p>
            }
          </li>
        }
      </ul>
    }
  `,
  styles: `
    .compose {
      max-width: 40rem;
      margin: 1.25rem 0 2rem;
    }
    .compose h2 {
      font-size: 1rem;
      margin-top: 0;
    }
    .actions {
      display: flex;
      justify-content: flex-end;
    }
    .list {
      list-style: none;
      margin: 1.25rem 0 0;
      padding: 0;
      display: flex;
      flex-direction: column;
      gap: 0.55rem;
      max-width: 48rem;
    }
    .item {
      padding: 0;
      overflow: hidden;
    }
    .question {
      width: 100%;
      display: flex;
      align-items: center;
      justify-content: space-between;
      gap: 1rem;
      padding: 0.95rem 1.1rem;
      background: none;
      border: none;
      font: inherit;
      font-weight: 600;
      color: var(--navy-900);
      text-align: left;
      cursor: pointer;
    }
    .question:hover {
      background: var(--grey-050);
    }
    .chevron {
      flex: none;
      transition: transform 0.15s ease;
      color: var(--grey-400);
    }
    .chevron.open {
      transform: rotate(180deg);
    }
    .answer {
      margin: 0;
      padding: 0 1.1rem 1.1rem;
      color: var(--grey-600);
      white-space: pre-wrap;
    }
  `,
})
export class FaqPage {
  readonly auth = inject(AuthService);
  private readonly service = inject(FaqService);

  readonly faqs = signal<Faq[]>([]);
  readonly loading = signal(true);
  readonly saving = signal(false);
  readonly error = signal('');
  private readonly open = signal(new Set<string>());

  question = '';
  answer = '';

  constructor() {
    this.load();
  }

  private load(): void {
    this.service.list().subscribe({
      next: (list) => {
        this.faqs.set(list);
        this.loading.set(false);
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível carregar o FAQ.'));
        this.loading.set(false);
      },
    });
  }

  create(): void {
    if (this.saving()) {
      return;
    }
    this.saving.set(true);
    this.error.set('');

    this.service.create(this.question, this.answer).subscribe({
      next: () => {
        this.question = '';
        this.answer = '';
        this.saving.set(false);
        this.load();
      },
      error: (err) => {
        this.error.set(errorMessage(err, 'Não foi possível publicar.'));
        this.saving.set(false);
      },
    });
  }

  toggle(id: string): void {
    const next = new Set(this.open());
    next.has(id) ? next.delete(id) : next.add(id);
    this.open.set(next);
  }

  isOpen(id: string): boolean {
    return this.open().has(id);
  }
}
