import axiosClient from './axiosClient';
import type { Budget, BudgetPayload } from '../types';

export const budgetApi = {
  list: async (month?: number, year?: number): Promise<Budget[]> => {
    const params: Record<string, number> = {};
    if (month !== undefined) params.month = month;
    if (year !== undefined) params.year = year;
    const { data } = await axiosClient.get<Budget[]>('/budgets', { params });
    return data;
  },

  create: async (payload: BudgetPayload): Promise<Budget> => {
    const { data } = await axiosClient.post<Budget>('/budgets', payload);
    return data;
  },

  update: async (id: number, payload: BudgetPayload): Promise<Budget> => {
    const { data } = await axiosClient.put<Budget>(`/budgets/${id}`, payload);
    return data;
  },

  remove: async (id: number): Promise<void> => {
    await axiosClient.delete(`/budgets/${id}`);
  },
};
