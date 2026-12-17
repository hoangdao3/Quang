import { Router } from '@angular/router';
import { Component, OnInit, EventEmitter, Output, AfterViewInit } from '@angular/core';
import { CommonModule, formatDate } from '@angular/common'; 
import { Observable, forkJoin, map, startWith, of, tap, catchError, switchMap, finalize } from 'rxjs'; 
import { ReactiveFormsModule, FormGroup, FormControl, Validators } from '@angular/forms';
import { AuthService, UserDto } from '../../../core/services/auth';
import { AppointmentService, BranchSimpleDto, DoctorDto, SpecialtyDto } from '../../../core/services/AppointmentService'; 
import { ToastrService } from 'ngx-toastr';
import { ChatService } from '../../../core/services/chat.service';
import * as AOS from 'aos';
import { Pagination } from '../../../shared/components/pagination/pagination';
// ✅ THÊM MỚI: Interface cho slot với trạng thái booked
interface TimeSlot {
  time: string;
  isBooked: boolean;
}

@Component({
  selector: 'app-appointment-booking',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule, Pagination],
  templateUrl: './appointment-booking.html',
  styleUrl: './appointment-booking.scss'
})
export class AppointmentBooking implements OnInit {
  doctorPage = 0; doctorSize = 6;
  private doctorFilterKey = '';
  @Output() chatWithDoctor = new EventEmitter<string>();

  currentUser: UserDto | null = null;
  allBranchesList: BranchSimpleDto[] = [];
  branches$: Observable<BranchSimpleDto[]> = of([]);
  allDoctors: DoctorDto[] = [];
  filteredDoctors$: Observable<DoctorDto[]> = of([]);
  specialties$: Observable<SpecialtyDto[]> = of([]); 

  bookingForm = new FormGroup({
    patientName: new FormControl({ value: '', disabled: true }, Validators.required),
    reason: new FormControl('', Validators.required),
    doctorNameFilter: new FormControl(''),
    branchFilter: new FormControl(''),
    specialtyFilter: new FormControl(''),
  });

  isLoading = true;

  // Trạng thái logic lịch hẹn
  selectedDoctor: DoctorDto | null = null;
  calendarDays: { date: string, label: string, dayOfWeek: string }[] = [];
  selectedDate: string | null = null; 
  isLoadingSlots = false;
  
  // ✅ ĐỔI: Từ string[] sang TimeSlot[]
  availableSlots: TimeSlot[] = [];
  selectedTime: string | null = null; 

  // Trạng thái dialog
  isConfirmModalOpen: boolean = false;
  isBooking: boolean = false;

  constructor(
    private authService: AuthService,
    private appointmentService: AppointmentService,
    private toastr: ToastrService,
    private chatService: ChatService,
    private router: Router
  ) {}

  ngOnInit(): void {
    AOS.init({ once: true });
    this.isLoading = true;
    forkJoin({
      user: this.authService.getCurrentUser(),
      branches: this.appointmentService.getBranchesSimple(), 
      doctors: this.appointmentService.getDoctors(),
      specialties: this.appointmentService.getSpecialties()
    }).subscribe({
      next: ({ user, branches, doctors, specialties }) => {
        this.currentUser = user;
        if (user) {
          this.bookingForm.patchValue({ patientName: user.fullName });
        }
        this.allBranchesList = branches;
        this.branches$ = of(branches);
        this.allDoctors = doctors;
        
        const uniqueSpecialties = this.filterUniqueSpecialties(specialties);
        this.specialties$ = of(uniqueSpecialties);

        this.filteredDoctors$ = this.bookingForm.valueChanges.pipe(
          startWith(this.bookingForm.value),
          map(formValue => {
            const key = JSON.stringify([formValue.doctorNameFilter, formValue.branchFilter, formValue.specialtyFilter]);
            if (key !== this.doctorFilterKey) { this.doctorPage = 0; this.doctorFilterKey = key; }
            return this.applyFilters(formValue);
          })
        );

        this.isLoading = false;
      },
      error: (err) => {
        this.toastr.error('Không thể tải dữ liệu cần thiết. Vui lòng thử lại.');
        console.error("Lỗi trong ngOnInit:", err);
        this.isLoading = false;
      }
    });
  }

  ngAfterViewInit() {
  AOS.refresh();
  }

  private filterUniqueSpecialties(specialties: SpecialtyDto[]): SpecialtyDto[] {
    const seen = new Set<string>();
    return specialties.filter(spec => {
      const isDuplicate = seen.has(spec.name);
      seen.add(spec.name);
      return !isDuplicate;
    });
  }

  applyFilters(filters: any): DoctorDto[] {
    let doctors = [...this.allDoctors];

    if (filters.doctorNameFilter) {
      const nameLower = filters.doctorNameFilter.toLowerCase();
      doctors = doctors.filter(doc => doc.fullName.toLowerCase().includes(nameLower));
    }
    if (filters.branchFilter) {
      doctors = doctors.filter(doc => doc.branchId === filters.branchFilter);
    }
    if (filters.specialtyFilter) {
      doctors = doctors.filter(doc => doc.specialty === filters.specialtyFilter);
    }

    return doctors;
  }

  selectDoctor(doctor: DoctorDto) {
  if (this.selectedDoctor?.id === doctor.id) {
    // Nếu đã chọn, bấm lại thì hủy chọn
    this.selectedDoctor = null;
    this.selectedDate = null;
    this.selectedTime = null;
    this.availableSlots = [];
    this.calendarDays = this.generateCalendarDays(7);
    console.log("Đã hủy chọn bác sĩ:", doctor);
    return;
  }
  // Chọn bác sĩ mới
  this.selectedDoctor = doctor;
  this.selectedDate = null; 
  this.selectedTime = null; 
  this.availableSlots = []; 
  this.calendarDays = this.generateCalendarDays(7);
  console.log("Đã chọn bác sĩ:", doctor);
}

  generateCalendarDays(numberOfDays: number): { date: string, label: string, dayOfWeek: string }[] {
    const days = [];
    const today = new Date();
    const locale = 'vi-VN'; 
    for (let i = 0; i < numberOfDays; i++) {
      const date = new Date(today);
      date.setDate(today.getDate() + i);
      days.push({
        date: formatDate(date, 'yyyy-MM-dd', 'en-US'),
        label: formatDate(date, 'dd/MM', locale),
        dayOfWeek: formatDate(date, 'EEE', locale)
      });
    }
    return days;
  }

  // ✅ CẬP NHẬT: Chỉ load available slots (bỏ gọi booked)
  selectDate(date: string) {
    if (!this.selectedDoctor || this.selectedDate === date) return;

    this.selectedDate = date;
    this.selectedTime = null;
    this.availableSlots = [];
    this.isLoadingSlots = true;

    console.log(`Đã chọn ngày ${formatDate(date, 'dd/MM/yyyy', 'en-US')}, đang tải giờ...`);

    this.appointmentService.getAvailableSlots(this.selectedDoctor.id, date).pipe(
      catchError(err => {
        console.error('Lỗi getAvailableSlots:', err);
        this.toastr.error(`Không thể tải giờ trống cho ngày ${formatDate(date, 'dd/MM/yyyy', 'en-US')}.`);
        return of([] as string[]);
      }),
      finalize(() => this.isLoadingSlots = false)
    ).subscribe((available: string[]) => {
      console.log('Available slots:', available);
      // Khi chỉ có available, đánh dấu tất cả là chưa booked
      this.availableSlots = (available || []).map(time => ({ time, isBooked: false }));
      console.log('Processed slots:', this.availableSlots);
    });
  }

  // ✅ THÊM MỚI: Lấy slots buổi sáng (7:00 - 12:59)
  getMorningSlots(): TimeSlot[] {
    return this.availableSlots.filter(slot => {
      const hour = parseInt(slot.time.split(':')[0]);
      return hour >= 7 && hour < 13;
    });
  }

  // ✅ THÊM MỚI: Lấy slots buổi chiều (13:00 - 18:00)
  getAfternoonSlots(): TimeSlot[] {
    return this.availableSlots.filter(slot => {
      const hour = parseInt(slot.time.split(':')[0]);
      return hour >= 13 && hour <= 18;
    });
  }

  // ✅ CẬP NHẬT: Chỉ cho phép chọn slot chưa bị book
  selectTime(time: string, isBooked: boolean) {
    if (isBooked) {
      this.toastr.warning('Khung giờ này đã có người đặt. Vui lòng chọn giờ khác.', 'Thông báo');
      return;
    }
    this.selectedTime = time;
  }

  getBranchDetails(branchId: string): BranchSimpleDto | undefined {
    return this.allBranchesList.find(b => b.id === branchId);
  }

  openConfirmModal() {
    if (!this.currentUser || !this.selectedDoctor || !this.selectedDate || !this.selectedTime) {
      this.toastr.error('Vui lòng chọn đầy đủ thông tin bác sĩ, ngày và giờ khám.');
      return;
    }
    if (this.bookingForm.get('reason')?.invalid) {
      this.toastr.warning('Vui lòng nhập lý do khám / triệu chứng.');
      this.bookingForm.get('reason')?.markAsTouched();
      return;
    }
    this.isConfirmModalOpen = true;
    console.log("Mở dialog tóm tắt.");
  }

  closeConfirmModal() {
    if (!this.isBooking) { 
      this.isConfirmModalOpen = false;
    }
  }

  onBookAppointment() {
    if (this.isBooking || !this.selectedDoctor || !this.selectedDate || !this.selectedTime) return;
    this.isBooking = true;
    const payload = {
      doctorId: this.selectedDoctor.id, branchId: this.selectedDoctor.branchId,
      appointmentTime: this.selectedDate + 'T' + this.selectedTime + '+07:00',
      notes: this.bookingForm.get('reason')?.value || ''
    };
    this.appointmentService.bookAppointment(payload).subscribe({
      next: appointment => {
        this.isConfirmModalOpen = false;
        this.appointmentService.createPayment(appointment.id).subscribe({
          next: payment => { this.isBooking = false; this.router.navigate(['/payments', payment.id]); },
          error: err => {
            this.isBooking = false;
            this.toastr.error(err.error?.message || 'Lịch hẹn đã được lưu. Bạn có thể thanh toán lại từ Lịch hẹn của tôi.');
            this.router.navigate(['/my-appointments']);
          }
        });
      },
      error: err => { this.isBooking = false; this.toastr.error(typeof err.error === 'string' ? err.error : err.error?.message || 'Không đặt được lịch hẹn.'); }
    });
  }

  /**
   * Bắt đầu chat với bác sĩ
   */
  startChat(doctorId: string): void {
    // Trigger mở chat bubble và tạo room với bác sĩ
    this.chatService.triggerOpenChatWith(doctorId);
  }
}
