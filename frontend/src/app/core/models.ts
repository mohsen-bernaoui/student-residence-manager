export type Role = 'STUDENT' | 'ADMIN';

export interface User {
  id: number;
  email: string;
  name: string;
  role: Role;
}

export interface Session {
  token: string;
  user: User;
}

export interface University {
  id: number;
  name: string;
  city: string;
}

export interface Residence {
  id: number;
  name: string;
  capacity: number;
  universityId: number | null;
  university: string | null;
  city: string | null;
  beds: number;
  freeBeds: number;
}

export type RoomType = 'SINGLE' | 'DOUBLE' | 'TRIPLE';

export const ROOM_TYPE: Record<RoomType, string> = {
  SINGLE: 'Single',
  DOUBLE: 'Double',
  TRIPLE: 'Triple',
};

export interface Room {
  id: number;
  number: number;
  type: RoomType;
  beds: number;
  free: number;
}

export interface Block {
  id: number;
  name: string;
  capacity: number;
  beds: number;
  rooms: Room[];
}

export interface ResidenceDetail {
  residence: Residence;
  academicYear: string;
  blocks: Block[];
}

export type ReservationStatus = 'PENDING' | 'CONFIRMED' | 'REJECTED' | 'CANCELLED';

export const RESERVATION_STATUS: Record<ReservationStatus, string> = {
  PENDING: 'Waiting for approval',
  CONFIRMED: 'Confirmed',
  REJECTED: 'Rejected',
  CANCELLED: 'Cancelled',
};

export interface Reservation {
  id: number;
  student: string;
  email: string;
  residence: string;
  block: string;
  room: number;
  academicYear: string;
  status: ReservationStatus;
  createdAt: string;
}

export interface CleaningTask {
  roomId: number;
  number: number;
  block: string;
  residence: string;
  lastCleanedOn: string;
  dueOn: string;
}
