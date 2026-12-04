import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-forbidden',
  imports: [RouterLink],
  template: `
    <div class="card empty">
      <h1>Acesso negado</h1>
      <p class="muted">Sua conta não tem permissão para ver esta página.</p>
      <a class="btn btn-primary" routerLink="/dashboard">Voltar ao painel</a>
    </div>
  `,
})
export class Forbidden {}
