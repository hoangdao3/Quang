import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Pagination } from './pagination';
import { boundPage } from '../../../core/models/page-result';

describe('Pagination', () => {
  let fixture: ComponentFixture<Pagination>;
  beforeEach(async () => {
    await TestBed.configureTestingModule({imports: [Pagination]}).compileComponents();
    fixture = TestBed.createComponent(Pagination);
  });

  it('shows an empty result and disables navigation when no records exist', () => {
    fixture.detectChanges();
    const root: HTMLElement = fixture.nativeElement;
    expect(root.textContent).toContain('0 kết quả');
    expect([...root.querySelectorAll('button')].every(button => button.disabled)).toBeTrue();
  });

  it('navigates to the next page and disables next/last on the final page', () => {
    fixture.componentRef.setInput('total', 21);
    fixture.componentRef.setInput('page', 1);
    fixture.componentRef.setInput('size', 10);
    fixture.detectChanges();
    const changed = jasmine.createSpy('pageChange');
    fixture.componentInstance.pageChange.subscribe(changed);
    const root: HTMLElement = fixture.nativeElement;
    (root.querySelector('[aria-label="Trang sau"]') as HTMLButtonElement).click();
    expect(changed).toHaveBeenCalledOnceWith(2);
    fixture.componentRef.setInput('page', 2);
    fixture.detectChanges();
    expect(root.textContent).toContain('21–21 / 21');
    expect((root.querySelector('[aria-label="Trang sau"]') as HTMLButtonElement).disabled).toBeTrue();
    expect((root.querySelector('[aria-label="Trang cuối"]') as HTMLButtonElement).disabled).toBeTrue();
  });

  it('keeps a bounded set of buttons for a large result set', () => {
    fixture.componentRef.setInput('total', 100000);
    fixture.componentRef.setInput('page', 5000);
    fixture.detectChanges();
    const root: HTMLElement = fixture.nativeElement;
    expect(root.querySelectorAll('button').length).toBeLessThanOrEqual(11);
    expect(root.textContent).toContain('…');
  });

  it('emits a page size selected by the user and blocks changes while loading', async () => {
    fixture.componentRef.setInput('total', 100);
    fixture.detectChanges();
    await fixture.whenStable();
    const changed = jasmine.createSpy('sizeChange');
    fixture.componentInstance.sizeChange.subscribe(changed);
    const select = fixture.nativeElement.querySelector('select') as HTMLSelectElement;
    select.selectedIndex = 2;
    select.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    expect(changed).toHaveBeenCalledOnceWith(20);
    fixture.componentRef.setInput('loading', true);
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
    expect(select.disabled).toBeTrue();
    expect([...fixture.nativeElement.querySelectorAll('button')].every((b: HTMLButtonElement) => b.disabled)).toBeTrue();
  });

  it('returns to a valid page after the last record is removed or the result becomes empty', () => {
    expect(boundPage(2, 20, 10)).toBe(1);
    expect(boundPage(8, 0, 10)).toBe(0);
    expect(boundPage(-1, 20, 10)).toBe(0);
  });
});
