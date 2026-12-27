import {
  Component,
  effect,
  inject,
  TemplateRef,
  ViewChild,
  ChangeDetectionStrategy,
} from '@angular/core';
import { FormBuilder, ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe } from '@ngx-translate/core';
import { NZ_MODAL_DATA, NzModalModule, NzModalRef } from 'ng-zorro-antd/modal';
import { NzUploadFile } from 'ng-zorro-antd/upload';
import { NzAlertComponent } from 'ng-zorro-antd/alert';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzSpinComponent } from 'ng-zorro-antd/spin';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzFormDirective } from 'ng-zorro-antd/form';
import { CarDto } from '@/app/domain/dto/CarDto';
import { injectCarQuery, injectUpdateCarMutation } from '@/app/api/car/car-service';
import { carPhotos, mainPhotoUid } from '@/app/shared/components/image-carousel/car-photos';
import { MessageService } from '@/app/shared/services/message.service';
import { SavingOverlayComponent } from '@/app/shared/components/saving-overlay/saving-overlay';
import { CarFormFieldsComponent } from '@/app/shared/components/car-form-fields/car-form-fields';
import {
  CarForm,
  createCarForm,
  isValidDraft,
} from '@/app/shared/components/car-form-fields/car-form';
import { AuthService } from '@/app/shared/services/auth.service';
import { Role } from '@/app/domain/enums/Role';

@Component({
  selector: 'app-edit-car-form',
  imports: [
    ReactiveFormsModule,
    TranslatePipe,
    NzModalModule,
    NzAlertComponent,
    NzButtonComponent,
    NzIconDirective,
    NzSpinComponent,
    NzFlexDirective,
    NzFormDirective,
    CarFormFieldsComponent,
    SavingOverlayComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './edit-car-component.html',
})
export class EditCarFormComponent {
  @ViewChild('msgTpl') private msgTpl!: TemplateRef<void>;

  protected readonly carId = inject<{ id: number }>(NZ_MODAL_DATA).id;
  private modalRef = inject(NzModalRef);
  protected msg = inject(MessageService);
  protected authService = inject(AuthService);
  protected readonly Role = Role;

  protected carQuery = injectCarQuery(() => this.carId);
  protected updateMutation = injectUpdateCarMutation();

  protected carDetailsForm: CarForm = createCarForm(inject(FormBuilder));
  protected fileList: NzUploadFile[] = [];
  protected coverUid: string | null = null;

  private prefilled = false;

  constructor() {
    effect(() => {
      const car = this.carQuery.data();
      if (car && !this.prefilled) {
        this.prefilled = true;
        this.prefillForm(car);
      }
    });
  }

  get isFormValid(): boolean {
    return this.carDetailsForm?.valid && this.fileList.length > 0;
  }

  get isDraftValid(): boolean {
    return isValidDraft(this.carDetailsForm);
  }

  /** Published, or about to be: everything is required. A draft may miss data and photos. */
  get canSave(): boolean {
    return this.carDetailsForm.getRawValue().isDraft ? this.isDraftValid : this.isFormValid;
  }

  private prefillForm(car: CarDto): void {
    this.carDetailsForm.patchValue({
      id: car.id,
      model: car.model,
      make: car.make,
      yearOfProduction: car.yearOfProduction,
      mileage: car.mileage,
      fuelType: car.fuelType,
      power: car.power,
      capacity: car.capacity,
      doorCount: car.doorCount,
      bodyType: car.bodyType,
      gearboxType: car.gearboxType,
      highlights: car.highlights,
      description: car.description,
      price: car.price,
      isDraft: car.isDraft,
      isPromoted: car.isPromoted,
    });
    this.fileList = carPhotos(car);
    this.coverUid = mainPhotoUid(car);
  }

  close(): void {
    this.modalRef.close();
  }

  /** Saves the form and publishes the draft, or takes the listing back to drafts. */
  toggleDraft(): void {
    this.submitForm(!this.carDetailsForm.getRawValue().isDraft);
  }

  submitForm(isDraft = !!this.carDetailsForm.getRawValue().isDraft): void {
    if (!(isDraft ? this.isDraftValid : this.isFormValid) || this.updateMutation.isPending())
      return;

    const { id, ...carFields } = this.carDetailsForm.getRawValue();

    const sorted = [...this.fileList].sort((a, b) =>
      a.uid === this.coverUid ? -1 : b.uid === this.coverUid ? 1 : 0,
    );

    const keepImageIds = sorted.filter((f) => !f.originFileObj).map((f) => Number(f.uid));
    const newImages = sorted.filter((f) => !!f.originFileObj).map((f) => f.originFileObj as File);

    this.updateMutation.mutate(
      {
        id: id!,
        car: { ...(carFields as Omit<CarDto, 'id' | 'images'>), isDraft },
        keepImageIds,
        newImages,
        newMainImage: !!sorted[0]?.originFileObj,
      },
      {
        onSuccess: () => {
          this.msg.success('car_saved_success', this.msgTpl);
          this.modalRef.close();
        },
        onError: () => {
          this.msg.error('car_saved_error', this.msgTpl);
        },
      },
    );
  }
}
