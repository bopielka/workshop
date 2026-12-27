import { FormBuilder, FormControl, FormGroup, ValidatorFn, Validators } from '@angular/forms';
import { CarDto } from '@/app/domain/dto/CarDto';
import { FuelType } from '@/app/domain/types/FuelType';
import { GearboxType } from '@/app/domain/types/GearboxType';
import { BodyType } from '@/app/domain/types/BodyType';

/** The editor gives HTML, and an emptied one still gives `<p></p>`: require some text. */
const requiredText: ValidatorFn = (control) =>
  String(control.value ?? '')
    .replace(/<[^>]*>/g, '')
    .trim()
    ? null
    : { required: true };

type CarFormValue = Omit<CarDto, 'images'>;

/** The car form used by "add car" and "edit car" and rendered by CarFormFieldsComponent. */
export type CarForm = FormGroup<{
  [K in keyof CarFormValue]: FormControl<CarFormValue[K] | null>;
}>;

/** A draft may miss data, but what is filled in has to be valid. */
export const isValidDraft = (form: CarForm): boolean =>
  Object.values(form.controls).every((control) => control.valid || control.hasError('required'));

export const createCarForm = (fb: FormBuilder): CarForm =>
  fb.group({
    id: fb.control<number | null>(null),
    make: fb.control<string | null>(null, Validators.required),
    model: fb.control<string | null>(null, Validators.required),
    yearOfProduction: fb.control<number | null>(null, [Validators.required, Validators.min(1886)]),
    mileage: fb.control<number | null>(null, [Validators.required, Validators.min(0)]),
    fuelType: fb.control<FuelType | null>(null, Validators.required),
    power: fb.control<number | null>(null, [Validators.required, Validators.min(1)]),
    capacity: fb.control<number | null>(null, [Validators.required, Validators.min(1)]),
    doorCount: fb.control<number | null>(null, [Validators.min(1), Validators.max(9)]),
    bodyType: fb.control<BodyType | null>(null, Validators.required),
    gearboxType: fb.control<GearboxType | null>(null, Validators.required),
    highlights: fb.control<string[] | null>([]),
    description: fb.control<string | null>(null, requiredText),
    price: fb.control<number | null>(null, [Validators.required, Validators.min(0)]),
    isDraft: fb.control<boolean | null>(false),
    isPromoted: fb.control<boolean | null>(false),
  });
