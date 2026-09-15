import React from 'react';
import clsx from 'clsx';

export const Button = React.forwardRef(({ 
  children, 
  variant = 'primary', 
  size = 'md', 
  className, 
  isLoading, 
  disabled, 
  ...props 
}, ref) => {
  const baseClasses = "inline-flex items-center justify-center font-bold transition-all duration-300 ease-out disabled:opacity-50 disabled:cursor-not-allowed";
  
  const variants = {
    primary: "bg-text-main text-primary hover:bg-[#302a25] hover:-translate-y-[2px] hover:shadow-lg hover:shadow-text-main/20 active:translate-y-0 active:shadow-md",
    secondary: "bg-accent text-text-main hover:bg-accent-dark hover:text-primary hover:-translate-y-[2px] hover:shadow-lg active:translate-y-0",
    outline: "border border-text-main/20 text-text-main bg-transparent hover:border-text-main hover:bg-text-main/5 hover:-translate-y-[2px] active:translate-y-0",
    ghost: "bg-transparent text-text-main hover:bg-text-main/5 hover:text-text-main hover:-translate-y-[2px] active:translate-y-0",
  };

  const sizes = {
    sm: "px-4 py-2 text-sm rounded-md",
    md: "px-7 py-3 text-base rounded-lg",
    lg: "px-8 py-4 text-lg rounded-xl",
    icon: "p-3 rounded-full",
  };

  return (
    <button
      ref={ref}
      disabled={disabled || isLoading}
      className={clsx(baseClasses, variants[variant], sizes[size], className)}
      {...props}
    >
      {isLoading ? (
        <svg className="animate-spin -ml-1 mr-2 h-4 w-4 text-current" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
          <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4"></circle>
          <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
        </svg>
      ) : null}
      {children}
    </button>
  );
});

Button.displayName = 'Button';
