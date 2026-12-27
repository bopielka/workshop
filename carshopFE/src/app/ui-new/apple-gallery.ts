import { ChangeDetectionStrategy, Component } from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { NzCarouselModule } from 'ng-zorro-antd/carousel';
import { NzEmptyComponent } from 'ng-zorro-antd/empty';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzImageService } from 'ng-zorro-antd/image';
import { ImageCarouselComponent } from '@/app/shared/components/image-carousel/image-carousel';

/** The app's photo carousel in the /ui-new look. */
@Component({
  selector: 'app-apple-gallery',
  imports: [TranslatePipe, NzCarouselModule, NzEmptyComponent, NzIconDirective],
  providers: [
    NzImageService,
    // the listing page looks for its carousel by this class
    { provide: ImageCarouselComponent, useExisting: AppleGalleryComponent },
  ],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './apple-gallery.html',
})
export class AppleGalleryComponent extends ImageCarouselComponent {
  protected readonly control =
    'absolute top-1/2 z-1 flex size-11 -translate-y-1/2 cursor-pointer items-center ' +
    'justify-center rounded-full border-0 bg-[rgb(210_210_215/0.64)] text-base text-apple-ink ' +
    'active:scale-95';
}
