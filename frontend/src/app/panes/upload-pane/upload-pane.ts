import { Component, computed, inject, signal } from '@angular/core';
import { HttpErrorResponse } from '@angular/common/http';
import { ApiService } from '../../core/api.service';
import { IngestResponse } from '../../core/models';
import { describeError } from '../../core/errors';
import { WorkbenchStore } from '../../core/workbench.store';

@Component({
  selector: 'app-upload-pane',
  templateUrl: './upload-pane.html',
  styleUrl: './upload-pane.css',
})
export class UploadPane {
  private readonly api = inject(ApiService);
  private readonly store = inject(WorkbenchStore);

  // What the user chose
  protected readonly fileName = signal<string | null>(null);
  protected readonly content = signal('');
  protected readonly chunkSize = signal(600);
  protected readonly chunkOverlap = signal(100);

  // What happened
  protected readonly uploading = signal(false);
  protected readonly result = signal<IngestResponse | null>(null);
  protected readonly error = signal<string | null>(null);

  // Overlap must stay below chunk size (same rule as the backend's @AssertTrue)
  protected readonly maxOverlap = computed(() => Math.min(1000, this.chunkSize() - 1));
  protected readonly canUpload = computed(() => this.content().length > 0 && !this.uploading());

  async onFileSelected(event: Event): Promise<void> {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (!file) {
      return;
    }
    this.fileName.set(file.name);
    this.content.set(await file.text());
    this.result.set(null);
    this.error.set(null);
  }

  /** How far along its range a slider is, for the filled part of the track. */
  protected fill(value: number, min: number, max: number): string {
    return `${((value - min) / Math.max(1, max - min)) * 100}%`;
  }

  onChunkSizeChange(value: string): void {
    this.chunkSize.set(Number(value));
    if (this.chunkOverlap() > this.maxOverlap()) {
      this.chunkOverlap.set(this.maxOverlap());   // keep overlap valid when size shrinks
    }
  }

  upload(): void {
    this.uploading.set(true);
    this.error.set(null);
    this.result.set(null);

    this.api.ingest({
      sourceDoc: this.fileName()!,
      content: this.content(),
      chunkSize: this.chunkSize(),
      chunkOverlap: this.chunkOverlap(),
    }).subscribe({
      next: (response) => {
        this.result.set(response);
        this.uploading.set(false);
        this.store.refreshDocuments();
      },
      error: (err: HttpErrorResponse) => {
        this.error.set(describeError(err));
        this.uploading.set(false);
      },
    });
  }
}

