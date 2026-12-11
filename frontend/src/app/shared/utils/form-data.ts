import { PersonInput, Registration } from '../../core/models/models';

export function formData(event: SubmitEvent): FormData {
  event.preventDefault();
  return new FormData(event.currentTarget as HTMLFormElement);
}

export function readText(data: FormData, name: string): string {
  return String(data.get(name) ?? '').trim();
}

export function credentials(data: FormData) {
  const password = String(data.get('password') ?? '');
  if (new TextEncoder().encode(password).length > 72) {
    throw new Error('La contraseña debe tener hasta 72 bytes.');
  }
  return { email: readText(data, 'email'), password };
}

export function person(data: FormData): PersonInput {
  const firstName = readText(data, 'firstName');
  const lastName = readText(data, 'lastName');
  if (!firstName || !lastName) throw new Error('Completa el nombre y los apellidos.');
  return { firstName, lastName, birthDate: readText(data, 'birthDate') };
}

export function registration(data: FormData): Registration {
  const login = credentials(data);
  if (!login.password.trim() || login.password.length < 8) {
    throw new Error('Usa al menos 8 caracteres para la contraseña.');
  }
  return {
    ...person(data),
    ...login,
    branchId: Number(data.get('branchId')),
    packageId: Number(data.get('packageId')),
  };
}
