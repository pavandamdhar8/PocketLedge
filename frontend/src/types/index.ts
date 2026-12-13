export type TransactionType = 'INCOME' | 'EXPENSE';

export type BudgetStatus = 'SAFE' | 'WARNING' | 'EXCEEDED';

export interface User {
  id: number;
  name: string;
  email: string;
  role: string;
  createdAt: string;
}

export interface AuthResponse {
  token: string;
  tokenType: string;
  expiresInMs: number;
  user: User;
}

export interface RegisterPayload {
  name: string;
  email: string;
  password: string;
  confirmPassword: string;
}

export interface LoginPayload {
  email: string;
  password: string;
}

export interface Category {
  id: number;
  name: string;
  type: TransactionType;
  isDefault: boolean;
  createdAt: string;
}

export interface CategoryPayload {
  name: string;
  type: TransactionType;
}

export interface Transaction {
  id: number;
  type: TransactionType;
  amount: number;
  categoryId: number;
  categoryName: string;
  description: string;
  transactionDate: string;
  createdAt: string;
  updatedAt: string;
}

export interface TransactionPayload {
  type: TransactionType;
  amount: number;
  categoryId: number;
  description: string;
  transactionDate: string;
}

export interface TransactionFilterParams {
  type?: TransactionType | '';
  categoryId?: number | '';
  startDate?: string;
  endDate?: string;
  search?: string;
  page?: number;
  size?: number;
  sortBy?: string;
  sortDir?: 'asc' | 'desc';
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface Budget {
  id: number;
  categoryId: number;
  categoryName: string;
  amount: number;
  spentAmount: number;
  remainingAmount: number;
  utilizationPercentage: number;
  status: BudgetStatus;
  month: number;
  year: number;
  createdAt: string;
  updatedAt: string;
}

export interface BudgetPayload {
  categoryId: number;
  amount: number;
  month: number;
  year: number;
}

export interface DashboardSummary {
  totalIncome: number;
  totalExpenses: number;
  currentBalance: number;
  monthlyIncome: number;
  monthlyExpenses: number;
  monthlySavings: number;
  transactionCount: number;
  totalBudget: number;
  totalBudgetSpent: number;
  budgetUtilizationPercentage: number;
  highestSpendingCategory: string;
  highestSpendingCategoryAmount: number;
  averageMonthlySpending: number;
  selectedMonth: number;
  selectedYear: number;
}

export interface CategoryExpense {
  categoryId: number;
  categoryName: string;
  totalAmount: number;
  percentage: number;
}

export interface MonthlyTrend {
  year: number;
  month: number;
  label: string;
  income: number;
  expense: number;
  savings: number;
}

export interface ApiErrorResponse {
  timestamp?: string;
  status?: number;
  error?: string;
  message?: string;
  path?: string;
  validationErrors?: Record<string, string>;
}
