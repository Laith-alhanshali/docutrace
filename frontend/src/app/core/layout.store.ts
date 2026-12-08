import { Injectable, effect, signal } from '@angular/core';

/** The four side panels that can be collapsed to a thin rail. */
export type Panel = 'workbenchLeft' | 'workbenchRight' | 'incidentsLeft' | 'incidentsRight';

type PanelState = Record<Panel, boolean>;

const KEY = 'docutrace.panels';
const ALL_OPEN: PanelState = { workbenchLeft: true, workbenchRight: true, incidentsLeft: true, incidentsRight: true };

/** Which side panels are open. Shared by every screen and remembered in the browser. */
@Injectable({ providedIn: 'root' })
export class LayoutStore {
  private readonly open = signal<PanelState>(read());

  constructor() {
    effect(() => {
      try {
        localStorage.setItem(KEY, JSON.stringify(this.open()));
      } catch {
        // storage unavailable: the layout just won't be remembered
      }
    });
  }

  isOpen(panel: Panel): boolean {
    return this.open()[panel];
  }

  toggle(panel: Panel): void {
    this.open.update((state) => ({ ...state, [panel]: !state[panel] }));
  }

  /** Grid columns for a three-pane screen: a panel is its width when open, a 44px rail when collapsed. */
  columns(left: Panel, leftWidth: number, right: Panel, rightWidth: number): string {
    const l = this.isOpen(left) ? `${leftWidth}px` : '44px';
    const r = this.isOpen(right) ? `${rightWidth}px` : '44px';
    return `${l} minmax(0, 1fr) ${r}`;
  }
}

function read(): PanelState {
  try {
    const saved = JSON.parse(localStorage.getItem(KEY) ?? 'null') as Partial<PanelState> | null;
    const legacyLeft = localStorage.getItem('docutrace.uploadOpen');   // the old single-panel setting
    return {
      ...ALL_OPEN,
      ...(legacyLeft === 'false' ? { workbenchLeft: false } : {}),
      ...(saved ?? {}),
    };
  } catch {
    return { ...ALL_OPEN };
  }
}
