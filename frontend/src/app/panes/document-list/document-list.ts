import { Component, inject, signal } from '@angular/core';
import { WorkbenchStore } from '../../core/workbench.store';
import { timeAgo } from '../../core/format';

@Component({
  selector: 'app-document-list',
  templateUrl: './document-list.html',
  styleUrl: './document-list.css',
})
export class DocumentList {
  protected readonly store = inject(WorkbenchStore);
  protected readonly timeAgo = timeAgo;

  /** The document whose delete button is waiting for a second click. */
  protected readonly confirming = signal<string | null>(null);
  private resetTimer?: ReturnType<typeof setTimeout>;

  onDelete(name: string, event: Event): void {
    event.stopPropagation();                       // don't also open the document
    if (this.confirming() === name) {
      this.confirming.set(null);
      this.store.deleteDocument(name);
      return;
    }
    this.confirming.set(name);
    clearTimeout(this.resetTimer);
    this.resetTimer = setTimeout(() => this.confirming.set(null), 3000);   // forget after 3 s
  }
}