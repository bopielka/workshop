import { Component, computed, inject, viewChild, ChangeDetectionStrategy } from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { toSignal } from '@angular/core/rxjs-interop';
import { map } from 'rxjs';
import { CurrencyPipe, DecimalPipe, LowerCasePipe, NgTemplateOutlet } from '@angular/common';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { NzUploadFile } from 'ng-zorro-antd/upload';
import { NzModalModule, NzModalService } from 'ng-zorro-antd/modal';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { ImageCarouselComponent } from '@/app/shared/components/image-carousel/image-carousel';
import { injectCarQuery, injectSetDraftMutation } from '@/app/api/car/car-service';
import { carPhotos, mainPhotoUid } from '@/app/shared/components/image-carousel/car-photos';
import { AuthService } from '@/app/shared/services/auth.service';
import { Role } from '@/app/domain/enums/Role';
import { EditCarFormComponent } from '@/app/views/edit-car-component/edit-car-component';
import { bindPageTitle } from '@/app/shared/services/page-title.strategy';

@Component({
  selector: 'app-view-car-component',
  imports: [
    ImageCarouselComponent,
    TranslatePipe,
    CurrencyPipe,
    DecimalPipe,
    LowerCasePipe,
    NgTemplateOutlet,
    NzModalModule,
    NzButtonComponent,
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
  protected authService = inject(AuthService);
  protected readonly Role = Role;

  protected carQuery = injectCarQuery(() => this.idParam());
  protected toggleDraftMutation = injectSetDraftMutation();
  private carousel = viewChild(ImageCarouselComponent);

  constructor() {
    bindPageTitle(() => this.title());
  }

  protected title = computed(() => {
    const car = this.carQuery.data();
    if (!car) return '';
    const name = [car.make, car.model].filter(Boolean).join(' ');
    return name || this.translateService.instant('draft');
  });

  protected carouselFiles = computed((): NzUploadFile[] => {
    const car = this.carQuery.data();
    return car ? carPhotos(car) : [];
  });

  protected coverUid = computed((): string | null => {
    const car = this.carQuery.data();
    return car ? mainPhotoUid(car) : null;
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
