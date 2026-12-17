import { TestBed } from '@angular/core/testing';

import { FooterComponent } from './footer-component';

describe('FooterComponent', () => {
  /** Renders the footer with the given answer to /version.json and returns the badge text. */
  async function badgeText(fetchResult: () => Promise<Response>): Promise<string | undefined> {
    vi.stubGlobal('fetch', vi.fn(fetchResult));
    await TestBed.configureTestingModule({
      imports: [FooterComponent],
    }).compileComponents();

    const fixture = TestBed.createComponent(FooterComponent);
    // the version arrives after fetch resolves
    return vi.waitFor(() => {
      fixture.detectChanges();
      const badge = fixture.nativeElement.querySelector('[data-testid="app-version"]');
      expect(badge).not.toBeNull();
      return badge.textContent.trim() as string;
    });
  }

  afterEach(() => vi.unstubAllGlobals());

  it('shows the version from /version.json', async () => {
    expect(await badgeText(async () => Response.json({ version: 'v1.4.2' }))).toBe('v1.4.2');
    expect(fetch).toHaveBeenCalledWith('/version.json', { cache: 'no-cache' });
  });

  it('shows "dev" in a local Docker stack', async () => {
    expect(await badgeText(async () => Response.json({ version: 'dev' }))).toBe('dev');
  });

  it('shows "dev" when the file is missing (npm start)', async () => {
    expect(await badgeText(async () => new Response('Not found', { status: 404 }))).toBe('dev');
  });

  it('shows "dev" when the request fails', async () => {
    expect(await badgeText(() => Promise.reject(new TypeError('offline')))).toBe('dev');
  });

  it('shows "dev" when the file is not JSON', async () => {
    expect(await badgeText(async () => new Response('<html>'))).toBe('dev');
  });
});
