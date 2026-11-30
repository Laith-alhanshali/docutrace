import { ComponentFixture, TestBed } from '@angular/core/testing';

import { TelemetryPane } from './telemetry-pane';

describe('TelemetryPane', () => {
  let component: TelemetryPane;
  let fixture: ComponentFixture<TelemetryPane>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [TelemetryPane],
    }).compileComponents();

    fixture = TestBed.createComponent(TelemetryPane);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
