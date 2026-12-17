import { TestBed } from '@angular/core/testing';

import { provideRouter } from '@angular/router';

import { describe, expect, it } from 'vitest';

import { App } from './app';

describe('App Shell', () => {
  it('should render the application navigation', async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(App);

    fixture.detectChanges();

    const element: HTMLElement =
      fixture.nativeElement;

    expect(element.textContent)
      .toContain('Panel Ward');

    expect(element.querySelectorAll('nav a').length)
      .toBe(9);
  });

  it('should toggle the sidebar state', async () => {
    await TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
      ],
    }).compileComponents();

    const fixture = TestBed.createComponent(App);

    const component = fixture.componentInstance;

    expect(component.menuOpen()).toBe(false);

    component.toggleMenu();

    expect(component.menuOpen()).toBe(true);

    component.closeMenu();

    expect(component.menuOpen()).toBe(false);
  });
});