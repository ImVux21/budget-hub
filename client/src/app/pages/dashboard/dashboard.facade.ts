import { inject, Injectable, signal } from '@angular/core';
import { Router } from '@angular/router';
import { StorageService } from '../../services/storage/storage.service';

@Injectable({
  providedIn: 'root'
})
export class DashboardFacade {
  private storageService = inject(StorageService);
  private router = inject(Router);

  firstName = signal<string>(this.storageService.getName() as string);

  formatText(value: string): string {
    if (!value) return '';
    return value.charAt(0).toUpperCase() + value.slice(1).toLowerCase();
  }

  navigateTo(route: string): void {
    this.router.navigate([route]);
  }
}
