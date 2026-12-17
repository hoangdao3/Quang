import { Component, Input, Output, EventEmitter, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { MedicalRecordService } from '../../../core/services/medical-record.service';

interface PerformedService {
  serviceId: string;
  serviceName: string;
  price: number;
}

interface MedicalRecordViewDto {
  id: string;
  appointmentId: string;
  diagnosis: string;
  icd10Code: string | null;
  createdAt: string;
  updatedAt: string;
  performedServices: PerformedService[];
  locked: boolean;
  esignature: string | null;
}

@Component({
  selector: 'app-medical-record-view-dialog',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './medical-record.html',
  styleUrls: ['./medical-record.scss']
})
export class MedicalRecordViewDialogComponent implements OnInit {
  @Input() appointmentId!: string;
  @Output() closed = new EventEmitter<void>();

  loading = true;
  error: string | null = null;
  data: MedicalRecordViewDto | null = null;

  constructor(
    private service: MedicalRecordService
  ) {}

  ngOnInit(): void {
    if (!this.appointmentId) {
      this.error = 'Thiếu appointmentId';
      this.loading = false;
      return;
    }
    this.service.getMedicalRecordByAppointment(this.appointmentId).subscribe({
      next: (res) => {
        this.data = res as MedicalRecordViewDto;
        this.loading = false;
      },
      error: () => {
        this.error = 'Không tải được bệnh án';
        this.loading = false;
      }
    });
  }

  close(): void {
    this.closed.emit();
  }

  getTotalPrice(): number {
    if (!this.data?.performedServices) return 0;
    return this.data.performedServices.reduce((sum, s) => sum + s.price, 0);
  }

}
