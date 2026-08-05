import { TestBed } from '@angular/core/testing';
import { ComponentRef } from '@angular/core';
import { StatusBadge } from './status-badge';

describe('StatusBadge', () => {
  function render(status: string): HTMLElement {
    const fixture = TestBed.createComponent(StatusBadge);
    const ref = fixture.componentRef as ComponentRef<StatusBadge>;
    ref.setInput('status', status);
    fixture.detectChanges();
    return fixture.nativeElement as HTMLElement;
  }

  it('maps APPROVED to a success tone', () => {
    const el = render('APPROVED');
    expect(el.querySelector('span')?.className).toContain('bg-emerald-100');
  });

  it('maps FAILED to a danger tone', () => {
    const el = render('FAILED');
    expect(el.querySelector('span')?.className).toContain('bg-rose-100');
  });

  it('falls back to neutral for unknown statuses', () => {
    const el = render('SOMETHING_ELSE');
    expect(el.querySelector('span')?.className).toContain('bg-slate-100');
  });
});
