import axiosClient from './axiosClient';
import type {
  PagedResponse,
  Transaction,
  TransactionFilterParams,
  TransactionPayload,
} from '../types';

export const transactionApi = {
  list: async (filters: TransactionFilterParams = {}): Promise<PagedResponse<Transaction>> => {
    const params: Record<string, string | number> = {};
    if (filters.type) params.type = filters.type;
    if (filters.categoryId) params.categoryId = filters.categoryId;
    if (filters.startDate) params.startDate = filters.startDate;
    if (filters.endDate) params.endDate = filters.endDate;
    if (filters.search?.trim()) params.search = filters.search.trim();
    if (filters.page !== undefined) params.page = filters.page;
    if (filters.size !== undefined) params.size = filters.size;
    if (filters.sortBy) params.sortBy = filters.sortBy;
    if (filters.sortDir) params.sortDir = filters.sortDir;

    const { data } = await axiosClient.get<PagedResponse<Transaction>>('/transactions', { params });
    return data;
  },

  getById: async (id: number): Promise<Transaction> => {
    const { data } = await axiosClient.get<Transaction>(`/transactions/${id}`);
    return data;
  },

  create: async (payload: TransactionPayload): Promise<Transaction> => {
    const { data } = await axiosClient.post<Transaction>('/transactions', payload);
    return data;
  },

  update: async (id: number, payload: TransactionPayload): Promise<Transaction> => {
    const { data } = await axiosClient.put<Transaction>(`/transactions/${id}`, payload);
    return data;
  },

  remove: async (id: number): Promise<void> => {
    await axiosClient.delete(`/transactions/${id}`);
  },
};
