import { Component, input, ChangeDetectionStrategy } from '@angular/core';
import { outputFromObservable } from '@angular/core/rxjs-interop';
import { Subject } from 'rxjs';
import { debounceTime } from 'rxjs/operators';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import {
  NzInputDirective,
  NzInputPrefixDirective,
  NzInputWrapperComponent,
} from 'ng-zorro-antd/input';
import { TranslateService } from '@ngx-translate/core';

@Component({
  selector: 'app-search-bar',
  imports: [NzIconDirective, NzInputWrapperComponent, NzInputDirective, NzInputPrefixDirective],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './search-bar.html',
})
export class SearchBarComponent {
  placeholder = input<string>('');

  private inputSubject = new Subject<string>();
  // one request after a second without typing, not one per key
  searchChange = outputFromObservable(this.inputSubject.pipe(debounceTime(1000)));

  constructor(protected translateService: TranslateService) {}

  protected onInput(value: string): void {
    this.inputSubject.next(value);
  }
}
