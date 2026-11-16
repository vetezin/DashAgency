import { ButtonHTMLAttributes, forwardRef, ReactNode } from 'react'
import { LoaderCircle } from 'lucide-react'

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'outline' | 'ghost' | 'destructive' | 'destructiveSoft'
  size?: 'sm' | 'md' | 'lg'
  leadingIcon?: ReactNode
  trailingIcon?: ReactNode
  isLoading?: boolean
}

export const Button = forwardRef<HTMLButtonElement, ButtonProps>(
  ({
    variant = 'primary',
    size = 'md',
    className = '',
    children,
    leadingIcon,
    trailingIcon,
    isLoading = false,
    disabled,
    ...props
  }, ref) => {
    const baseStyles = 'inline-flex shrink-0 items-center justify-center whitespace-nowrap rounded-lg border font-medium transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background active:translate-y-px disabled:pointer-events-none disabled:opacity-50'
    
    const variants = {
      primary: 'border-primary/20 bg-primary text-primary-foreground shadow-sm shadow-primary/15 hover:-translate-y-px hover:bg-primary/90 hover:shadow-md hover:shadow-primary/20',
      secondary: 'border-transparent bg-secondary text-secondary-foreground hover:bg-secondary/80',
      outline: 'border-border bg-background text-foreground shadow-sm hover:border-primary/25 hover:bg-secondary/70',
      ghost: 'border-transparent bg-transparent text-muted-foreground hover:bg-secondary hover:text-foreground',
      destructive: 'border-destructive/20 bg-destructive text-destructive-foreground shadow-sm shadow-destructive/15 hover:-translate-y-px hover:bg-destructive/90',
      destructiveSoft: 'border-destructive/20 bg-destructive/10 text-destructive hover:bg-destructive/15',
    }

    const sizes = {
      sm: 'px-3 py-1.5 text-sm gap-1.5',
      md: 'px-4 py-2.5 text-sm gap-2',
      lg: 'px-6 py-3 text-base gap-2',
    }

    return (
      <button
        ref={ref}
        className={`${baseStyles} ${variants[variant]} ${sizes[size]} ${className}`}
        disabled={disabled || isLoading}
        aria-busy={isLoading || undefined}
        {...props}
      >
        {isLoading ? <LoaderCircle className="h-4 w-4 animate-spin" aria-hidden="true" /> : leadingIcon}
        {children}
        {!isLoading && trailingIcon}
      </button>
    )
  }
)
Button.displayName = 'Button'

interface IconButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
  variant?: 'primary' | 'secondary' | 'outline' | 'ghost' | 'destructive' | 'destructiveSoft'
  size?: 'sm' | 'md' | 'lg'
}

export const IconButton = forwardRef<HTMLButtonElement, IconButtonProps>(
  ({ variant = 'ghost', size = 'md', className = '', children, ...props }, ref) => {
    const baseStyles = 'inline-flex items-center justify-center rounded-lg border transition-all duration-200 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-ring focus-visible:ring-offset-2 focus-visible:ring-offset-background active:translate-y-px disabled:pointer-events-none disabled:opacity-50'
    
    const variants = {
      primary: 'border-primary/20 bg-primary text-primary-foreground shadow-sm hover:bg-primary/90',
      secondary: 'border-transparent bg-secondary text-secondary-foreground hover:bg-secondary/80',
      outline: 'border-border bg-background text-foreground shadow-sm hover:bg-secondary',
      ghost: 'border-transparent bg-transparent text-muted-foreground hover:bg-secondary hover:text-foreground',
      destructive: 'border-destructive/20 bg-destructive text-destructive-foreground hover:bg-destructive/90',
      destructiveSoft: 'border-destructive/20 bg-destructive/10 text-destructive hover:bg-destructive/15',
    }

    const sizes = {
      sm: 'p-1.5',
      md: 'p-2',
      lg: 'p-3',
    }

    return (
      <button
        ref={ref}
        className={`${baseStyles} ${variants[variant]} ${sizes[size]} ${className}`}
        {...props}
      >
        {children}
      </button>
    )
  }
)
IconButton.displayName = 'IconButton'
