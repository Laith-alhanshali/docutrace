import { Component, ElementRef, HostListener, effect, inject, signal, viewChild } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { WorkbenchStore } from '../../core/workbench.store';
import { splitCitations } from '../../core/citations';

@Component({
  selector: 'app-chat-pane',
  imports: [DecimalPipe],
  templateUrl: './chat-pane.html',
  styleUrl: './chat-pane.css',
})
export class ChatPane {
  protected readonly store = inject(WorkbenchStore);
  protected readonly question = signal('');
  protected readonly topK = signal(5);
  protected readonly kMenuOpen = signal(false);
  protected readonly splitCitations = splitCitations;
  protected readonly topKOptions = [
    { k: 1, hint: 'precise' }, { k: 2, hint: '' }, { k: 3, hint: '' },
    { k: 5, hint: 'default' }, { k: 8, hint: '' }, { k: 10, hint: 'broad' },
  ];
  private readonly messagesEl = viewChild<ElementRef<HTMLElement>>('messages');
  private readonly host = inject(ElementRef<HTMLElement>);

  constructor() {
    // Scroll to the bottom whenever a message is added or "thinking" appears
    effect(() => {
      this.store.entries();
      this.store.sending();
      const el = this.messagesEl()?.nativeElement;
      if (el) {
        setTimeout(() => el.scrollTo({ top: el.scrollHeight, behavior: 'smooth' }));
      }
    });
  }

  /** Close the top-K menu when clicking anywhere outside it. */
  @HostListener('document:click', ['$event'])
  onDocumentClick(event: MouseEvent): void {
    const picker = this.host.nativeElement.querySelector('.picker');
    if (this.kMenuOpen() && picker && !picker.contains(event.target as Node)) {
      this.kMenuOpen.set(false);
    }
  }

  @HostListener('document:keydown.escape')
  onEscape(): void {
    this.kMenuOpen.set(false);
  }

  pickTopK(k: number): void {
    this.topK.set(k);
    this.kMenuOpen.set(false);
  }

  send(): void {
    const text = this.question().trim();
    if (!text || this.store.sending()) {
      return;
    }
    this.store.ask(text, this.topK());
    this.question.set('');
  }
}
