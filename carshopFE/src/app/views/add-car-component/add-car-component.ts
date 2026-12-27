import { Component, inject, TemplateRef, ViewChild, ChangeDetectionStrategy } from '@angular/core';
import { Router } from '@angular/router';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { NzUploadFile } from 'ng-zorro-antd/upload';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzFormDirective } from 'ng-zorro-antd/form';
import { PageWrapperComponent } from '@/app/layout/page-wrapper/page-wrapper';
import { CarDto } from '@/app/domain/dto/CarDto';
import { injectCreateCarMutation } from '@/app/api/car/car-service';
import { MessageService } from '@/app/shared/services/message.service';
import { SavingOverlayComponent } from '@/app/shared/components/saving-overlay/saving-overlay';
import { CarFormFieldsComponent } from '@/app/shared/components/car-form-fields/car-form-fields';
import {
  CarForm,
  createCarForm,
  isValidDraft,
} from '@/app/shared/components/car-form-fields/car-form';

@Component({
  selector: 'app-add-car-component',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    NzButtonComponent,
    NzIconDirective,
    NzFormDirective,
    PageWrapperComponent,
    CarFormFieldsComponent,
    SavingOverlayComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './add-car-component.html',
})
export class AddCarComponent {
  @ViewChild('msgTpl') private msgTpl!: TemplateRef<void>;

  protected carDetailsForm: CarForm = createCarForm(inject(FormBuilder));
  protected fileList: NzUploadFile[] = [];
  protected coverUid: string | null = null;

  protected readonly manageUrl: string = '/manage-cars';
  private router = inject(Router);
  protected msg = inject(MessageService);
  protected createCarMutation = injectCreateCarMutation();

  get isFormValid(): boolean {
    return this.carDetailsForm.valid && this.fileList.length > 0;
  }

  get isDraftValid(): boolean {
    return isValidDraft(this.carDetailsForm);
  }

  submitForm(isDraft = false): void {
    if (!(isDraft ? this.isDraftValid : this.isFormValid) || this.createCarMutation.isPending())
      return;

    const { id: _id, ...carFields } = this.carDetailsForm.getRawValue();

    const files = [...this.fileList]
      .sort((a, b) => (a.uid === this.coverUid ? -1 : b.uid === this.coverUid ? 1 : 0))
      .map((f) => f.originFileObj as File)
      .filter(Boolean);

    this.createCarMutation.mutate(
      { car: { ...(carFields as Omit<CarDto, 'id' | 'images'>), isDraft }, images: files },
      {
        onSuccess: () => {
          this.msg.success('car_saved_success', this.msgTpl);
          this.router.navigate([this.manageUrl]);
        },
        onError: () => {
          this.msg.error('car_saved_error', this.msgTpl);
        },
      },
    );
  }
}
