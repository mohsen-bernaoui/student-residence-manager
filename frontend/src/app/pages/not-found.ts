import { Component } from '@angular/core';
import { RouterLink } from '@angular/router';

@Component({
  selector: 'app-not-found',
  imports: [RouterLink],
  template: `
    <h1 tabindex="-1">Page not found</h1>
    <p><a routerLink="/">See the residences</a></p>
  `,
})
export class NotFound {}
