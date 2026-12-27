import { Component, inject, signal, ChangeDetectionStrategy } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzModalModule, NzModalService } from 'ng-zorro-antd/modal';
import { NzTooltipDirective } from 'ng-zorro-antd/tooltip';
import { EditCarFormComponent } from '@/app/views/edit-car-component/edit-car-component';
import { CarsGridComponent } from '@/app/shared/components/cars-grid/cars-grid';
import {
  CARS_PAGE_SIZE,
  injectCarsPageForManageQuery,
  injectDeleteCarMutation,
  injectSetDraftMutation,
} from '@/app/api/car/car-service';

@Component({
  selector: 'app-manage-cars-component',
  imports: [
    TranslatePipe,
    PageWrapperComponent,
    NzIconDirective,
    NzButtonComponent,
    NzModalModule,
    NzTooltipDirective,
    RouterLink,
    CarsGridComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './manage-cars-component.html',
})
export class ManageCarsComponent {
  protected readonly pageSize = CARS_PAGE_SIZE;
  protected currentPage = signal(1);
  protected searchQuery = signal('');

  protected carsQuery = injectCarsPageForManageQuery(
    () => this.currentPage() - 1,
    () => this.searchQuery(),
  );

  private deleteMutation = injectDeleteCarMutation();
  protected setDraftMutation = injectSetDraftMutation();
  private modal = inject(NzModalService);

  constructor(protected translateService: TranslateService) {}

  protected onPageChange(page: number): void {
    this.currentPage.set(page);
  }

  protected onSearchChange(search: string): void {
    this.searchQuery.set(search);
    this.currentPage.set(1);
  }

  protected onDelete(id: number): void {
    this.modal.confirm({
      nzTitle: this.translateService.instant('delete_car_confirm'),
      nzOkText: this.translateService.instant('remove_car_btn'),
      nzOkDanger: true,
      nzCancelText: this.translateService.instant('cancel'),
      nzOnOk: () => this.deleteMutation.mutate(id),
    });
  }

  /** false publishes a draft, true hides a published listing (back to drafts). */
  protected onSetDraft(id: number, isDraft: boolean): void {
    this.setDraftMutation.mutate({ id, isDraft });
  }

  protected onEdit(id: number): void {
    this.modal.create({
      nzContent: EditCarFormComponent,
      nzData: { id },
      nzTitle: this.translateService.instant('edit'),
      nzWidth: '90vw',
      nzFooter: null,
    });
  }
}
