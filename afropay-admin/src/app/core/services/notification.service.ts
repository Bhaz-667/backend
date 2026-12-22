import { Injectable, inject } from '@angular/core';
import { MessageService } from 'primeng/api';

@Injectable({ providedIn: 'root' })
export class NotificationService {
  private ms = inject(MessageService);
  success(detail: string): void { this.ms.add({ severity: 'success', summary: 'Succès', detail }); }
  error(detail: string): void { this.ms.add({ severity: 'error', summary: 'Erreur', detail, life: 6000 }); }
  warn(detail: string): void { this.ms.add({ severity: 'warn', summary: 'Attention', detail }); }
}
