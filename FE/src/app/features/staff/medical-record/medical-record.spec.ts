import { ComponentFixture, TestBed } from '@angular/core/testing';

import { MedicalRecord } from './medical-record';
import { MedicalRecordService } from '../../../core/services/medical-record.service';
import { of } from 'rxjs';

describe('MedicalRecord', () => {
  let component: MedicalRecord;
  let fixture: ComponentFixture<MedicalRecord>;
  let service: jasmine.SpyObj<MedicalRecordService>;

  beforeEach(async () => {
    service = jasmine.createSpyObj('MedicalRecordService', ['getStaffAppointments', 'changeStaffStatus']);
    service.getStaffAppointments.and.returnValue(of({
      content: [
        { id: 'a', status: 'PENDING', hasMedicalRecord: false },
        { id: 'b', status: 'CONFIRMED', hasMedicalRecord: false },
        { id: 'c', status: 'PENDING', hasMedicalRecord: true },
        { id: 'd', status: 'PENDING_BILLING', hasMedicalRecord: true }
      ],
      number: 0, totalElements: 4, totalPages: 1, size: 10,
      first: true, last: true, empty: false, numberOfElements: 4, sort: {}, pageable: {}
    }));
    service.changeStaffStatus.and.returnValue(of(undefined));
    await TestBed.configureTestingModule({
      imports: [MedicalRecord],
      providers: [{ provide: MedicalRecordService, useValue: service }]
    })
    .compileComponents();

    fixture = TestBed.createComponent(MedicalRecord);
    component = fixture.componentInstance;
    fixture.detectChanges();
  });

  it('offers actions only for eligible appointments and keeps billing available', () => {
    const rows = fixture.nativeElement.querySelectorAll('.action-buttons');
    expect(rows[0].querySelectorAll('button').length).toBe(2);
    expect(rows[1].querySelectorAll('button').length).toBe(1);
    expect(rows[2].querySelector('button')).toBeNull();
    expect(rows[3].textContent).toContain('Xem bệnh án');
  });

  it('requires confirmation and sends the selected appointment ID', () => {
    spyOn(window, 'confirm').and.returnValues(false, true, true);
    const rows = fixture.nativeElement.querySelectorAll('.action-buttons');
    rows[1].querySelector('button').click();
    expect(service.changeStaffStatus).not.toHaveBeenCalled();
    rows[0].querySelector('button').click();
    expect(service.changeStaffStatus).toHaveBeenCalledWith('a', 'CONFIRMED');
    rows[1].querySelector('button').click();
    expect(service.changeStaffStatus).toHaveBeenCalledWith('b', 'CANCELED');
    expect(service.getStaffAppointments).toHaveBeenCalledTimes(3);
  });
});
