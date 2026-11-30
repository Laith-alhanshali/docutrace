import { ComponentFixture, TestBed } from '@angular/core/testing';

import { InspectorPane } from './inspector-pane';

describe('InspectorPane', () => {
  let component: InspectorPane;
  let fixture: ComponentFixture<InspectorPane>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [InspectorPane],
    }).compileComponents();

    fixture = TestBed.createComponent(InspectorPane);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
