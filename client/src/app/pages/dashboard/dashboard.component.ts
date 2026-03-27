import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { DashboardFacade } from './dashboard.facade';

@Component({
  selector: 'app-dashboard',
  templateUrl: './dashboard.component.html',
  standalone: true,
  imports: [],
  styleUrls: ['./dashboard.component.scss'],
  changeDetection: ChangeDetectionStrategy.OnPush
})
export class DashboardComponent {
  private facade = inject(DashboardFacade);
  errorMsg: Array<string> = [];
  firstName = this.facade.firstName;

  formatText(value: string): string {
    return this.facade.formatText(value);
  }

  navigateTo(route: string): void {
    this.facade.navigateTo(route);
  }
}
