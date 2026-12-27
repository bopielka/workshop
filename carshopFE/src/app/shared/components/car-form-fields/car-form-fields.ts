import {
  Component,
  DestroyRef,
  inject,
  input,
  model,
  OnInit,
  ChangeDetectionStrategy,
} from '@angular/core';
import { Editor, NgxEditorComponent, NgxEditorMenuComponent, Toolbar } from 'ngx-editor';
import { ReactiveFormsModule } from '@angular/forms';
import { TranslatePipe, TranslateService } from '@ngx-translate/core';
import { NzUploadComponent, NzUploadFile } from 'ng-zorro-antd/upload';
import {
  NzFormControlComponent,
  NzFormItemComponent,
  NzFormLabelComponent,
} from 'ng-zorro-antd/form';
import { NzInputDirective, NzInputWrapperComponent } from 'ng-zorro-antd/input';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzOptionComponent, NzSelectComponent } from 'ng-zorro-antd/select';
import { NzAutocompleteModule } from 'ng-zorro-antd/auto-complete';
import { NzButtonComponent } from 'ng-zorro-antd/button';
import { NzCheckboxComponent } from 'ng-zorro-antd/checkbox';
import { NzColDirective, NzRowDirective } from 'ng-zorro-antd/grid';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { HighlightsFieldComponent } from '@/app/shared/components/highlights-field/highlights-field';
import { ImageCarouselComponent } from '@/app/shared/components/image-carousel/image-carousel';
import { fuelTypes } from '@/app/domain/types/FuelType';
import { gearboxTypes } from '@/app/domain/types/GearboxType';
import { BodyType, bodyTypes } from '@/app/domain/types/BodyType';
import { CAR_MAKES, CAR_MODELS } from '@/app/domain/data/car-models';
import { NzMessageService } from 'ng-zorro-antd/message';
import { CarForm } from './car-form';

/** Keep in sync with spring.servlet.multipart.max-file-size in the backend. */
const MAX_PHOTO_SIZE_BYTES = 10 * 1024 * 1024;
const MAX_PHOTOS = 8;

@Component({
  selector: 'app-car-form-fields',
  imports: [
    ReactiveFormsModule,
    NzFormItemComponent,
    NzFormLabelComponent,
    NzFormControlComponent,
    NzInputDirective,
    NzInputWrapperComponent,
    NzUploadComponent,
    NzIconDirective,
    NzSelectComponent,
    NzOptionComponent,
    NzAutocompleteModule,
    NzButtonComponent,
    NzCheckboxComponent,
    NzRowDirective,
    NzColDirective,
    NzFlexDirective,
    TranslatePipe,
    ImageCarouselComponent,
    HighlightsFieldComponent,
    NgxEditorComponent,
    NgxEditorMenuComponent,
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './car-form-fields.html',
})
export class CarFormFieldsComponent implements OnInit {
  form = input.required<CarForm>();
  fileList = model.required<NzUploadFile[]>();
  coverUid = model<string | null>(null);

  protected readonly editor = new Editor();
  protected readonly toolbar: Toolbar = [
    ['bold', 'italic', 'underline'],
    ['bullet_list', 'ordered_list'],
  ];

  protected readonly maxPhotos = MAX_PHOTOS;
  protected fuelTypes = fuelTypes;
  protected gearboxTypes = gearboxTypes;

  protected makeSuggestions: string[] = [];
  protected modelSuggestions: string[] = [];
  private availableModelsForMake: string[] = [];

  private message = inject(NzMessageService);

  constructor(protected translateService: TranslateService) {
    inject(DestroyRef).onDestroy(() => this.editor.destroy());
  }

  ngOnInit(): void {
    // the make may be filled in already (an edited car)
    const make = this.form().controls.make;
    this.updateAvailableModels(make.value ?? '');
    make.valueChanges.subscribe((value) => this.updateAvailableModels(value ?? ''));
  }

  private updateAvailableModels(make: string): void {
    this.availableModelsForMake = CAR_MODELS[make.toLowerCase().trim()] ?? [];
    this.modelSuggestions = [...this.availableModelsForMake];
  }

  protected onMakeInput(value: string): void {
    const v = value.toLowerCase();
    this.makeSuggestions = v ? CAR_MAKES.filter((m) => m.toLowerCase().includes(v)) : [];
  }

  protected onModelInput(value: string): void {
    if (!this.availableModelsForMake.length) return;
    const v = value.toLowerCase();
    this.modelSuggestions = v
      ? this.availableModelsForMake.filter((m) => m.toLowerCase().includes(v))
      : [...this.availableModelsForMake];
  }

  protected get sortedBodyTypes(): BodyType[] {
    return [...bodyTypes].sort((a, b) =>
      this.translateService.instant(a).localeCompare(this.translateService.instant(b)),
    );
  }

  beforeUpload = (file: NzUploadFile, chosen: NzUploadFile[]): boolean => {
    const rawFile = file as unknown as File;
    if (this.fileList().length >= MAX_PHOTOS) {
      // many can be chosen at once: said once, at the last one
      if (file === chosen.at(-1)) {
        this.message.error(this.translateService.instant('too_many_photos', { max: MAX_PHOTOS }));
      }
      return false;
    }
    if (rawFile.size > MAX_PHOTO_SIZE_BYTES) {
      this.message.error(this.translateService.instant('photo_too_large', { name: rawFile.name }));
      return false;
    }
    this.fileList.update((list) => [
      ...list,
      {
        uid: file.uid,
        name: rawFile.name,
        size: rawFile.size,
        type: rawFile.type,
        originFileObj: rawFile,
        status: 'done' as const,
        percent: 100,
      },
    ]);
    return false;
  };

  onRemoveFile(uid: string): void {
    this.fileList.update((list) => list.filter((f) => f.uid !== uid));
    if (this.coverUid() === uid) this.coverUid.set(null);
  }

  onSetCover(uid: string): void {
    this.coverUid.set(uid);
  }
}
