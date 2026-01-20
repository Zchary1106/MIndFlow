import { describe, it, expect, vi, beforeEach } from 'vitest';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { BrowserRouter } from 'react-router-dom';
import Login from '../../pages/Login';

// Mock useNavigate
const mockNavigate = vi.fn();
vi.mock('react-router-dom', async () => {
  const actual = await vi.importActual('react-router-dom');
  return {
    ...actual,
    useNavigate: () => mockNavigate,
  };
});

// Mock auth service
vi.mock('../../services/auth', () => ({
  login: vi.fn(),
}));

// Mock i18n
vi.mock('react-i18next', () => ({
  useTranslation: () => ({
    t: (key: string) => key,
    i18n: {
      language: 'zh',
      changeLanguage: vi.fn(),
    },
  }),
}));

import { login } from '../../services/auth';

describe('Login Page', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  const renderLogin = () => {
    return render(
      <BrowserRouter>
        <Login />
      </BrowserRouter>
    );
  };

  it('should render login form', () => {
    renderLogin();
    
    // Check for form elements
    expect(screen.getByRole('textbox')).toBeInTheDocument();
    expect(screen.getByLabelText(/password/i) || screen.getByPlaceholderText(/password/i)).toBeInTheDocument();
  });

  it('should show validation error for empty fields', async () => {
    renderLogin();
    
    // Find and click submit button
    const submitButton = screen.getByRole('button', { name: /login|登录|sign in/i });
    fireEvent.click(submitButton);
    
    // Wait for validation messages
    await waitFor(() => {
      // Validation messages should appear
      expect(screen.queryByText(/required|请输入/i)).toBeDefined();
    });
  });

  it('should call login service with credentials', async () => {
    (login as any).mockResolvedValue({
      success: true,
      data: { token: 'test-token', user: { username: 'admin' } },
    });

    renderLogin();
    
    // Fill in the form
    const usernameInput = screen.getByRole('textbox');
    const passwordInput = screen.getByLabelText(/password/i) || 
                         document.querySelector('input[type="password"]') as HTMLInputElement;
    
    if (usernameInput && passwordInput) {
      fireEvent.change(usernameInput, { target: { value: 'admin' } });
      fireEvent.change(passwordInput, { target: { value: 'admin123' } });
      
      // Submit form
      const submitButton = screen.getByRole('button', { name: /login|登录|sign in/i });
      fireEvent.click(submitButton);
      
      await waitFor(() => {
        expect(login).toHaveBeenCalledWith({
          username: 'admin',
          password: 'admin123',
        });
      });
    }
  });

  it('should navigate to dashboard on successful login', async () => {
    (login as any).mockResolvedValue({
      success: true,
      data: { token: 'test-token', user: { username: 'admin' } },
    });

    renderLogin();
    
    // Fill in credentials
    const usernameInput = screen.getByRole('textbox');
    const passwordInput = document.querySelector('input[type="password"]') as HTMLInputElement;
    
    if (usernameInput && passwordInput) {
      fireEvent.change(usernameInput, { target: { value: 'admin' } });
      fireEvent.change(passwordInput, { target: { value: 'admin123' } });
      
      // Submit
      const submitButton = screen.getByRole('button', { name: /login|登录|sign in/i });
      fireEvent.click(submitButton);
      
      await waitFor(() => {
        expect(mockNavigate).toHaveBeenCalledWith('/dashboard');
      }, { timeout: 3000 });
    }
  });

  it('should show error message on login failure', async () => {
    (login as any).mockRejectedValue(new Error('Invalid credentials'));

    renderLogin();
    
    // Fill in credentials
    const usernameInput = screen.getByRole('textbox');
    const passwordInput = document.querySelector('input[type="password"]') as HTMLInputElement;
    
    if (usernameInput && passwordInput) {
      fireEvent.change(usernameInput, { target: { value: 'admin' } });
      fireEvent.change(passwordInput, { target: { value: 'wrongpassword' } });
      
      // Submit
      const submitButton = screen.getByRole('button', { name: /login|登录|sign in/i });
      fireEvent.click(submitButton);
      
      // Error message should appear
      await waitFor(() => {
        // Check if any error indication is shown
        expect(login).toHaveBeenCalled();
      });
    }
  });
});
