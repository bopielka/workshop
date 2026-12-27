import { Component, ChangeDetectionStrategy, signal } from '@angular/core';
import { NzIconDirective } from 'ng-zorro-antd/icon';
import { NzFooterComponent } from 'ng-zorro-antd/layout';
import { NzFlexDirective } from 'ng-zorro-antd/flex';
import { NzTagComponent } from 'ng-zorro-antd/tag';
import { TranslatePipe } from '@ngx-translate/core';

@Component({
  selector: 'app-footer-component',
  imports: [NzFooterComponent, NzFlexDirective, NzIconDirective, NzTagComponent, TranslatePipe],
  changeDetection: ChangeDetectionStrategy.Eager,
  templateUrl: './footer-component.html',
})
export class FooterComponent {
  /**
   * The version from /version.json, written by the Docker image: vX.Y.Z after a deploy, "dev" in a
   * local stack. Without the file (`npm start`) or when it cannot be read: "dev" as well. A silent
   * deploy writes vX.Y.Z+commit, a deploy of another branch its name+commit; the badge shows only the
   * part before the + (the file keeps the commit).
   */
  readonly version = signal<string | null>(null);

  constructor() {
    void this.loadVersion().then((version) => this.version.set(version ?? 'dev'));
  }

  private async loadVersion(): Promise<string | null> {
    try {
      const response = await fetch('/version.json', { cache: 'no-cache' });
      if (!response.ok) {
        return null;
      }
      const { version } = (await response.json()) as { version?: unknown };
      return typeof version === 'string' && version ? version.split('+')[0] : null;
    } catch {
      return null;
    }
  }
}
