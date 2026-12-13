import axiosClient from './axiosClient';
import type { Budget, CategoryExpense, DashboardSummary, MonthlyTrend } from '../types';

export const analyticsApi = {
  getSummary: async (month?: number, year?: number): Promise<DashboardSummary> => {
    const params: Record<string, number> = {};
    if (month !== undefined) params.month = month;
    if (year !== undefined) params.year = year;
    const { data } = await axiosClient.get<DashboardSummary>('/analytics/summary', { params });
    return data;
  },

  getCategoryExpenses: async (month?: number, year?: number): Promise<CategoryExpense[]> => {
    const params: Record<string, number> = {};
    if (month !== undefined) params.month = month;
    if (year !== undefined) params.year = year;
    const { data } = await axiosClient.get<CategoryExpense[]>('/analytics/category-expenses', { params });
    return data;
  },

  getMonthlyTrend: async (months = 6, year?: number): Promise<MonthlyTrend[]> => {
    const params: Record<string, number> = {};
    if (year !== undefined) {
      params.year = year;
    } else {
      params.months = months;
    }
    const { data } = await axiosClient.get<MonthlyTrend[]>('/analytics/monthly', { params });
    return data;
  },

  getBudgetStatus: async (month?: number, year?: number): Promise<Budget[]> => {
    const params: Record<string, number> = {};
    if (month !== undefined) params.month = month;
    if (year !== undefined) params.year = year;
    const { data } = await axiosClient.get<Budget[]>('/analytics/budget-status', { params });
    return data;
  },
};
