import { Component, ElementRef, effect, inject } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { WorkbenchStore } from '../../core/workbench.store';
import { chunkLabel } from '../../core/citations';
import { LayoutStore } from '../../core/layout.store';

@Component({
  selector: 'app-inspector-pane',
  imports: [DecimalPipe],
  templateUrl: './inspector-pane.html',
  styleUrl: './inspector-pane.css',
})
export class InspectorPane {
  protected readonly store = inject(WorkbenchStore);
  protected readonly chunkLabel = chunkLabel;
  protected readonly layout = inject(LayoutStore);
  private readonly host = inject(ElementRef<HTMLElement>);

  constructor() {
    // When a citation is clicked, scroll its chunk into view
    effect(() => {
      const label = this.store.selected();
      if (!label) {
        return;
      }
      setTimeout(() => {
        const card = this.host.nativeElement.querySelector(`[data-label="${CSS.escape(label)}"]`);
        card?.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
      });
    });
  }
}