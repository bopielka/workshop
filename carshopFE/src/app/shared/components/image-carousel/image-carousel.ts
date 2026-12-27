import {
  Component,
  effect,
  EventEmitter,
  inject,
  input,
  OnDestroy,
  Output,
  signal,
  ViewChild,
  ChangeDetectionStrategy,
} from '@angular/core';
import { TranslatePipe } from '@ngx-translate/core';
import { NzUploadFile } from 'ng-zorro-antd/upload';
import { NzCarouselComponent, NzCarouselModule } from 'ng-zorro-antd/carousel';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzTypographyComponent } from 'ng-zorro-antd/typography';
import { NzEmptyComponent } from 'ng-zorro-antd/empty';
import { NzImageService } from 'ng-zorro-antd/image';

@Component({
  selector: 'app-image-carousel',
  imports: [
    NzCarouselModule,
    NzFlexDirective,
    NzIconDirective,
    NzTypographyComponent,
    NzEmptyComponent,
    TranslatePipe,
  ],
  providers: [NzImageService],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './image-carousel.html',
})
export class ImageCarouselComponent implements OnDestroy {
  protected readonly control =
    'absolute top-1/2 z-1 flex size-11 -translate-y-1/2 cursor-pointer items-center ' +
    'justify-center rounded-full border-0 bg-[rgb(210_210_215/0.64)] text-base text-(--text) ' +
    'active:scale-95';

  fileList = input<NzUploadFile[]>([]);
  coverUid = input<string | null>(null);

  @Output() removeFile = new EventEmitter<string>();
  @Output() setCover = new EventEmitter<string>();

  @ViewChild(NzCarouselComponent) private nzCarousel!: NzCarouselComponent;

  private imageService = inject(NzImageService);

  protected previewUrls = new Map<string, string>();
  protected activeIndex = signal(0);
  private pendingNavigateTo: number | null = null;

  constructor() {
    effect(() => {
      const list = this.fileList();
      const incoming = new Set(list.map((f) => f.uid));

      this.previewUrls.forEach((url, uid) => {
        if (!incoming.has(uid)) {
          if (url.startsWith('blob:')) URL.revokeObjectURL(url);
          this.previewUrls.delete(uid);
        }
      });

      for (const file of list) {
        if (this.previewUrls.has(file.uid)) continue;
        if (file.thumbUrl) {
          this.previewUrls.set(file.uid, file.thumbUrl);
        } else if (file.url) {
          this.previewUrls.set(file.uid, file.url);
        } else if (file.originFileObj) {
          this.previewUrls.set(file.uid, URL.createObjectURL(file.originFileObj));
        }
      }

      if (this.pendingNavigateTo !== null) {
        const target = Math.min(this.pendingNavigateTo, list.length - 1);
        this.pendingNavigateTo = null;
        setTimeout(() => this.nzCarousel?.goTo(target), 0);
      }
    });
  }

  ngOnDestroy(): void {
    this.previewUrls.forEach((url) => {
      if (url.startsWith('blob:')) URL.revokeObjectURL(url);
    });
  }

  private get currentIndex(): number {
    return this.nzCarousel?.activeIndex ?? 0;
  }

  get isCurrentMain(): boolean {
    const file = this.fileList()[this.currentIndex];
    return !!file && file.uid === this.coverUid();
  }

  removeCurrent(): void {
    const index = this.currentIndex;
    const file = this.fileList()[index];
    if (!file) return;
    this.pendingNavigateTo = index > 0 ? index - 1 : 0;
    this.removeFile.emit(file.uid);
  }

  setAsCover(): void {
    const file = this.fileList()[this.currentIndex];
    if (file) this.setCover.emit(file.uid);
  }

  preview(index = this.currentIndex): void {
    const images = this.fileList().map((file) => ({
      src: this.previewUrls.get(file.uid) ?? '',
      alt: file.name,
    }));
    if (!images.length) return;
    this.imageService.preview(images).switchTo(index);
  }

  protected prev(): void {
    const len = this.fileList().length;
    this.activeIndex.set((this.activeIndex() - 1 + len) % len);
    this.nzCarousel?.pre();
  }

  protected next(): void {
    const len = this.fileList().length;
    this.activeIndex.set((this.activeIndex() + 1) % len);
    this.nzCarousel?.next();
  }
}
