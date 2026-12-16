import { Component, computed, inject, input, ChangeDetectionStrategy } from '@angular/core';
import { Router } from '@angular/router';
import { CurrencyPipe, DecimalPipe, NgTemplateOutlet } from '@angular/common';
import { TranslatePipe } from '@ngx-translate/core';
import { NzCardComponent } from 'ng-zorro-antd/card';
import { NzRibbonComponent } from 'ng-zorro-antd/badge';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzTypographyComponent } from 'ng-zorro-antd/typography';
import { NzEmptyComponent } from 'ng-zorro-antd/empty';
import { carImageUrl } from '@/app/api/car/car-http-client';
import { CarCardDto } from '@/app/domain/dto/CarCardDto';

@Component({
  selector: 'app-car-card-component',
  imports: [
    CurrencyPipe,
    DecimalPipe,
    NgTemplateOutlet,
    TranslatePipe,
    NzCardComponent,
    NzRibbonComponent,
    NzFlexDirective,
    NzTypographyComponent,
    NzEmptyComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './car-card-component.html',
})
export class CarCardComponent {
  car = input.required<CarCardDto>();

  /** The default grey of secondary text is too faint on the orange draft card. */
  protected secondaryText = computed(() => (this.car().isDraft ? 'text-(--warning-9)' : ''));

  private router = inject(Router);

  get imageUrl(): string | null {
    const image = this.car().mainImage;
    return image ? carImageUrl(image.id) : null;
  }

  navigate(): void {
    this.router.navigate(['/cars', this.car().id]);
  }
}
