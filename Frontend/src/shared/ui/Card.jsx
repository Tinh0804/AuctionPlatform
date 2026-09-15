import React from 'react';
import clsx from 'clsx';

export const Card = React.forwardRef(({ 
  children, 
  className,
  hoverable = true,
  ...props 
}, ref) => {
  return (
    <div
      ref={ref}
      className={clsx(
        "bg-white rounded-2xl p-6 md:p-8",
        "shadow-sm border border-text-main/5",
        "transition-all duration-300 ease-out",
        hoverable && "hover:-translate-y-1 hover:shadow-xl hover:border-text-main/10",
        className
      )}
      {...props}
    >
      {children}
    </div>
  );
});

Card.displayName = 'Card';
