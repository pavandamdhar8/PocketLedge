import axiosClient from './axiosClient';
import type { Category, CategoryPayload, TransactionType } from '../types';

export const categoryApi = {
  list: async (type?: TransactionType): Promise<Category[]> => {
    const params = type ? { type } : undefined;
    const { data } = await axiosClient.get<Category[]>('/categories', { params });
    return data;
  },

  create: async (payload: CategoryPayload): Promise<Category> => {
    const { data } = await axiosClient.post<Category>('/categories', payload);
    return data;
  },

  update: async (id: number, payload: CategoryPayload): Promise<Category> => {
    const { data } = await axiosClient.put<Category>(`/categories/${id}`, payload);
    return data;
  },

  remove: async (id: number): Promise<void> => {
    await axiosClient.delete(`/categories/${id}`);
  },
};
