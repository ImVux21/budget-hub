import { Component } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { PaymentControllerService } from '../../services/services/payment-controller.service';
import { CreatePaymentDto } from '../../services/models/create-payment-dto';
import { CreatePaymentItemDto } from '../../services/models/create-payment-item-dto';
import { Router } from '@angular/router';

@Component({
  selector: 'app-payments',
  standalone: true,
  imports: [CommonModule, FormsModule],
  templateUrl: './payments.component.html',
  styleUrl: './payments.component.scss'
})
export class PaymentsComponent {
  paymentAmount: number = 50000;
  paymentDescription: string = 'Test MoMo Payment from BudgetHub';
  isLoading: boolean = false;
  errorMessage: string = '';

  constructor(private paymentService: PaymentControllerService, private router: Router) {}

  onSubmit() {
    this.isLoading = true;
    this.errorMessage = '';

    const item: CreatePaymentItemDto = {
      id: 'test-momo-item-1',
      amount: this.paymentAmount,
      ivaRate: 0.0, // MoMo amount must be integer
      supplierId: '1'
    };

    const paymentDTO: CreatePaymentDto = {
      description: this.paymentDescription,
      correlationId: crypto.randomUUID(),
      items: [item],
      currency: 'VND',
      movementType: 'DEBIT',
      paymentMethodId: 'momo'
    };

    this.paymentService.createPaymentIntent({ body: paymentDTO }).subscribe({
      next: (response) => {
        if (response.paymentIntentId && response.paymentIntentId.startsWith('http')) {
          // The backend embeds the payUrl into paymentIntentId
          window.location.href = response.paymentIntentId;
        } else {
          this.isLoading = false;
          this.errorMessage = 'Failed to retrieve MoMo Pay URL.';
        }
      },
      error: (err) => {
        console.error('Payment Error', err);
        this.isLoading = false;
        this.errorMessage = err?.error?.message || 'An error occurred during payment processing.';
      }
    });
  }
}
