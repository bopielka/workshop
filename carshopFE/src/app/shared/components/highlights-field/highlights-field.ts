import {
  afterNextRender,
  Component,
  computed,
  ElementRef,
  inject,
  Injector,
  signal,
  viewChildren,
  ChangeDetectionStrategy,
} from '@angular/core';
import { ControlValueAccessor, NG_VALUE_ACCESSOR } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzInputDirective } from 'ng-zorro-antd/input';

/**
 * The listing's highlights ("heated seats", …), a form control of string[]. Every one is a plain text
 * field; "+" adds the next one once the last has some text. Empty fields are left out of the value.
 */
@Component({
  selector: 'app-highlights-field',
  imports: [TranslatePipe, NzButtonComponent, NzFlexDirective, NzIconDirective, NzInputDirective],
  providers: [{ provide: NG_VALUE_ACCESSOR, useExisting: HighlightsFieldComponent, multi: true }],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './highlights-field.html',
})
export class HighlightsFieldComponent implements ControlValueAccessor {
  protected rows = signal<string[]>([]);
  protected canAdd = computed(() => this.rows().at(-1)?.trim() !== '');

  private fields = viewChildren<ElementRef<HTMLInputElement>>('field');
  private injector = inject(Injector);
  private onChange: (value: string[]) => void = () => undefined;

  writeValue(value: string[] | null): void {
    this.rows.set(value ?? []);
  }

  registerOnChange(onChange: (value: string[]) => void): void {
    this.onChange = onChange;
  }

  registerOnTouched(): void {
    // nothing depends on "touched"
  }

  protected add(): void {
    if (!this.canAdd()) return; // Enter, or a second click before the button is redrawn
    this.rows.update((rows) => [...rows, '']);
    afterNextRender(() => this.fields().at(-1)?.nativeElement.focus(), { injector: this.injector });
  }

  protected change(index: number, text: string): void {
    this.rows.update((rows) => rows.map((old, i) => (i === index ? text : old)));
    this.emit();
  }

  protected remove(index: number): void {
    this.rows.update((rows) => rows.filter((_, i) => i !== index));
    this.emit();
  }

  private emit(): void {
    this.onChange(
      this.rows()
        .map((text) => text.trim())
        .filter(Boolean),
    );
  }
}
