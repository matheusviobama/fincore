import { DOCUMENT } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { ButtonModule } from 'primeng/button';
import { navigation } from './app.routes';

@Component({
  selector: 'app-root',
  imports: [RouterLink, RouterLinkActive, RouterOutlet, ButtonModule],
  templateUrl: './app.html',
})
export class App {
  private readonly document = inject(DOCUMENT);
  protected readonly navigation = navigation;
  protected readonly dark = signal(false);

  constructor() {
    const browser = this.document.defaultView;
    const savedTheme = browser?.localStorage.getItem('fincore.theme');
    this.setDark(savedTheme ? savedTheme === 'dark' : browser?.matchMedia('(prefers-color-scheme: dark)').matches ?? false);
  }

  protected toggleTheme(): void {
    const dark = !this.dark();
    this.setDark(dark);
    this.document.defaultView?.localStorage.setItem('fincore.theme', dark ? 'dark' : 'light');
  }

  private setDark(dark: boolean): void {
    this.dark.set(dark);
    this.document.documentElement.classList.toggle('dark-theme', dark);
  }
}
