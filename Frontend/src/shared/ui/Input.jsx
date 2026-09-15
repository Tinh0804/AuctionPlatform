import React from 'react';
import clsx from 'clsx';

export const Input = React.forwardRef(({ 
  label,
  error,
  helperText,
  className,
  id,
  fullWidth = true,
  ...props 
}, ref) => {
  const inputId = id || React.useId();
  
  return (
    <div className={clsx("flex flex-col gap-1.5", fullWidth && "w-full", className)}>
      {label && (
        <label htmlFor={inputId} className="text-sm font-semibold text-text-main/80">
          {label}
        </label>
      )}
      <input
        ref={ref}
        id={inputId}
        className={clsx(
          "px-4 py-3 bg-white/50 border border-text-main/10 rounded-lg text-text-main placeholder:text-text-main/30",
          "transition-all duration-300 ease-out",
          "hover:border-text-main/30 hover:bg-white/80",
          "focus:outline-none focus:border-text-main focus:ring-1 focus:ring-text-main focus:bg-white",
          "disabled:opacity-50 disabled:cursor-not-allowed disabled:hover:border-text-main/10",
          error && "border-red-500/50 focus:border-red-500 focus:ring-red-500/20 hover:border-red-500/50"
        )}
        {...props}
      />
      {(error || helperText) && (
        <span className={clsx("text-xs font-medium", error ? "text-red-500" : "text-text-main/50")}>
          {error || helperText}
        </span>
      )}
    </div>
  );
});

Input.displayName = 'Input';
