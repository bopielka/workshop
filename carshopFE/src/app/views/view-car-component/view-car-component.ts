import {
  Component,
  computed,
  effect,
  inject,
  viewChild,
  ChangeDetectionStrategy,
} from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { CurrencyPipe, DecimalPipe, LowerCasePipe } from '@angular/common';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { NzSpinComponent } from 'ng-zorro-antd/spin';
import { NzUploadFile } from 'ng-zorro-antd/upload';
import { NzModalModule, NzModalService } from 'ng-zorro-antd/modal';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzColDirective, NzRowDirective } from 'ng-zorro-antd/grid';
import { NzDescriptionsModule } from 'ng-zorro-antd/descriptions';
import { NzCardComponent } from 'ng-zorro-antd/card';
import { NzStatisticComponent } from 'ng-zorro-antd/statistic';
import { NzTagComponent } from 'ng-zorro-antd/tag';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';
import { ImageCarouselComponent } from '@/app/shared/components/image-carousel/image-carousel';
import { injectCarQuery, injectSetDraftMutation } from '@/app/api/car/car-service';
import { carImageUrl } from '@/app/api/car/car-http-client';
import { AuthService } from '@/app/shared/services/auth.service';
import { Role } from '@/app/domain/enums/Role';
import { EditCarFormComponent } from '@/app/views/edit-car-component/edit-car-component';
import { bindPageTitle } from '@/app/shared/services/page-title.strategy';

@Component({
  selector: 'app-view-car-component',
  imports: [
    PageWrapperComponent,
    ImageCarouselComponent,
    TranslatePipe,
    CurrencyPipe,
    DecimalPipe,
    LowerCasePipe,
    NzSpinComponent,
    NzModalModule,
    NzButtonComponent,
    NzIconDirective,
    NzFlexDirective,
    NzRowDirective,
    NzColDirective,
    NzDescriptionsModule,
    NzCardComponent,
    NzStatisticComponent,
    NzTagComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './view-car-component.html',
})
export class ViewCarComponent {
  private idParam = toSignal(
    inject(ActivatedRoute).paramMap.pipe(map((p) => Number(p.get('id')))),
    { initialValue: 0 },
  );
  private modalService = inject(NzModalService);
  private translateService = inject(TranslateService);
  private router = inject(Router);
  protected authService = inject(AuthService);
  protected readonly Role = Role;

  protected carQuery = injectCarQuery(() => this.idParam());
  protected toggleDraftMutation = injectSetDraftMutation();
  private carousel = viewChild(ImageCarouselComponent);

  constructor() {
    bindPageTitle(() => this.title());

    // e.g. 404 – a missing car, or a draft opened by someone who is not a manager
    effect(() => {
      if (this.carQuery.isError()) {
        this.router.navigate(['/home']);
      }
    });
  }

  protected title = computed(() => {
    const car = this.carQuery.data();
    if (!car) return '';
    const name = [car.make, car.model].filter(Boolean).join(' ');
    return name || this.translateService.instant('draft');
  });

  protected carouselFiles = computed((): NzUploadFile[] => {
    const car = this.carQuery.data();
    if (!car) return [];
    const main = car.images.find((img) => img.isMain);
    const rest = car.images.filter((img) => !img.isMain);
    return (main ? [main, ...rest] : car.images).map((img) => ({
      uid: String(img.id),
      name: img.filename,
      url: carImageUrl(img.id),
    }));
  });

  protected coverUid = computed((): string | null => {
    const car = this.carQuery.data();
    if (!car) return null;
    const main = car.images.find((img) => img.isMain);
    return main ? String(main.id) : null;
  });

  protected openGallery(): void {
    this.carousel()?.preview(0);
  }

  protected toggleDraft(): void {
    const car = this.carQuery.data();
    if (!car) return;
    this.toggleDraftMutation.mutate({ id: car.id, isDraft: !car.isDraft });
  }

  protected openEditModal(): void {
    this.modalService.create({
      nzContent: EditCarFormComponent,
      nzData: { id: this.idParam() },
      nzTitle: this.translateService.instant('edit'),
      nzWidth: '90vw',
      nzFooter: null,
    });
  }
}
