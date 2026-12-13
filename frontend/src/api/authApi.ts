import axiosClient from './axiosClient';
import type { AuthResponse, LoginPayload, RegisterPayload, User } from '../types';

export const authApi = {
  register: async (payload: RegisterPayload): Promise<AuthResponse> => {
    const { data } = await axiosClient.post<AuthResponse>('/auth/register', payload);
    return data;
  },

  login: async (payload: LoginPayload): Promise<AuthResponse> => {
    const { data } = await axiosClient.post<AuthResponse>('/auth/login', payload);
    return data;
  },

  logout: async (): Promise<void> => {
    await axiosClient.post('/auth/logout');
  },

  me: async (): Promise<User> => {
    const { data } = await axiosClient.get<User>('/auth/me');
    return data;
  },

  updateProfile: async (name: string): Promise<User> => {
    const { data } = await axiosClient.put<User>('/auth/profile', { name });
    return data;
  },

  changePassword: async (payload: {
    currentPassword: string;
    newPassword: string;
    confirmPassword: string;
  }): Promise<{ message: string }> => {
    const { data } = await axiosClient.put<{ message: string }>('/auth/password', payload);
    return data;
  },
};
