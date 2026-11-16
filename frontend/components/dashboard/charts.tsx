'use client'

import { ReactNode } from 'react'

// Progress Bar
interface ProgressBarProps {
  value: number
  max?: number
  color?: 'primary' | 'success' | 'warning' | 'destructive' | 'info'
  showLabel?: boolean
  size?: 'sm' | 'md' | 'lg'
  label?: string
}

export function ProgressBar({ 
  value, 
  max = 100, 
  color = 'primary',
  showLabel = false,
  size = 'md',
  label
}: ProgressBarProps) {
  const percentage = Math.min((value / max) * 100, 100)
  
  const colorClasses = {
    primary: 'bg-primary',
    success: 'bg-success',
    warning: 'bg-warning',
    destructive: 'bg-destructive',
    info: 'bg-info'
  }

  const sizeClasses = {
    sm: 'h-1',
    md: 'h-2',
    lg: 'h-3'
  }

  return (
    <div className="w-full">
      {(showLabel || label) && (
        <div className="flex items-center justify-between mb-1.5">
          {label && <span className="text-sm text-muted-foreground">{label}</span>}
          {showLabel && <span className="text-sm font-medium text-foreground">{Math.round(percentage)}%</span>}
        </div>
      )}
      <div className={`w-full ${sizeClasses[size]} bg-secondary rounded-full overflow-hidden`}>
        <div 
          className={`${sizeClasses[size]} ${colorClasses[color]} rounded-full transition-all duration-500`}
          style={{ width: `${percentage}%` }}
        />
      </div>
    </div>
  )
}

// Horizontal Bar Chart
interface HorizontalBarItem {
  label: string
  value: number
  color?: 'primary' | 'success' | 'warning' | 'destructive' | 'info'
}

interface HorizontalBarChartProps {
  data: HorizontalBarItem[]
  showValues?: boolean
  formatValue?: (value: number) => string
}

export function HorizontalBarChart({ data, showValues = true, formatValue }: HorizontalBarChartProps) {
  const maxValue = Math.max(...data.map(d => d.value))
  
  const colorClasses = {
    primary: 'bg-primary',
    success: 'bg-success',
    warning: 'bg-warning',
    destructive: 'bg-destructive',
    info: 'bg-info'
  }

  return (
    <div className="space-y-3">
      {data.map((item, index) => {
        const percentage = (item.value / maxValue) * 100
        return (
          <div key={index} className="space-y-1.5">
            <div className="flex items-center justify-between text-sm">
              <span className="text-muted-foreground truncate mr-2">{item.label}</span>
              {showValues && (
                <span className="font-medium text-foreground whitespace-nowrap">
                  {formatValue ? formatValue(item.value) : item.value}
                </span>
              )}
            </div>
            <div className="w-full h-2 bg-secondary rounded-full overflow-hidden">
              <div 
                className={`h-full ${colorClasses[item.color || 'primary']} rounded-full transition-all duration-500`}
                style={{ width: `${percentage}%` }}
              />
            </div>
          </div>
        )
      })}
    </div>
  )
}

// Vertical Bar Chart
interface VerticalBarItem {
  label: string
  value: number
  secondaryValue?: number
}

interface VerticalBarChartProps {
  data: VerticalBarItem[]
  height?: number
  showLegend?: boolean
  primaryLabel?: string
  secondaryLabel?: string
}

export function VerticalBarChart({ 
  data, 
  height = 200,
  showLegend = true,
  primaryLabel = 'Receita',
  secondaryLabel = 'Despesa'
}: VerticalBarChartProps) {
  const maxValue = Math.max(
    ...data.map(d => Math.max(d.value, d.secondaryValue || 0))
  )

  return (
    <div>
      <div className="flex items-end justify-between gap-2" style={{ height }}>
        {data.map((item, index) => {
          const primaryHeight = (item.value / maxValue) * 100
          const secondaryHeight = item.secondaryValue ? (item.secondaryValue / maxValue) * 100 : 0
          
          return (
            <div key={index} className="flex-1 flex flex-col items-center gap-2">
              <div className="w-full flex items-end justify-center gap-1" style={{ height: height - 24 }}>
                <div 
                  className="flex-1 max-w-6 bg-primary/80 rounded-t transition-all duration-500 hover:bg-primary"
                  style={{ height: `${primaryHeight}%` }}
                  title={`${primaryLabel}: ${item.value}`}
                />
                {item.secondaryValue !== undefined && (
                  <div 
                    className="flex-1 max-w-6 bg-destructive/60 rounded-t transition-all duration-500 hover:bg-destructive/80"
                    style={{ height: `${secondaryHeight}%` }}
                    title={`${secondaryLabel}: ${item.secondaryValue}`}
                  />
                )}
              </div>
              <span className="text-xs text-muted-foreground whitespace-nowrap">{item.label}</span>
            </div>
          )
        })}
      </div>
      
      {showLegend && (
        <div className="flex items-center justify-center gap-6 mt-4 pt-4 border-t border-border">
          <div className="flex items-center gap-2">
            <div className="w-3 h-3 rounded bg-primary/80" />
            <span className="text-sm text-muted-foreground">{primaryLabel}</span>
          </div>
          <div className="flex items-center gap-2">
            <div className="w-3 h-3 rounded bg-destructive/60" />
            <span className="text-sm text-muted-foreground">{secondaryLabel}</span>
          </div>
        </div>
      )}
    </div>
  )
}

// Donut Chart (simulated)
interface DonutSegment {
  label: string
  value: number
  color: string
}

interface DonutChartProps {
  data: DonutSegment[]
  centerLabel?: string
  centerValue?: string
}

export function DonutChart({ data, centerLabel, centerValue }: DonutChartProps) {
  const total = data.reduce((sum, item) => sum + item.value, 0)
  let currentOffset = 0

  return (
    <div className="relative">
      <div className="flex items-center gap-6">
        <div className="relative w-32 h-32">
          <svg viewBox="0 0 36 36" className="w-full h-full -rotate-90">
            {data.map((item, index) => {
              const percentage = (item.value / total) * 100
              const strokeDasharray = `${percentage} ${100 - percentage}`
              const strokeDashoffset = -currentOffset
              currentOffset += percentage

              return (
                <circle
                  key={index}
                  cx="18"
                  cy="18"
                  r="14"
                  fill="none"
                  stroke={item.color}
                  strokeWidth="4"
                  strokeDasharray={strokeDasharray}
                  strokeDashoffset={strokeDashoffset}
                  className="transition-all duration-500"
                />
              )
            })}
            <circle
              cx="18"
              cy="18"
              r="10"
              fill="var(--card)"
            />
          </svg>
          {(centerLabel || centerValue) && (
            <div className="absolute inset-0 flex flex-col items-center justify-center">
              {centerValue && <span className="text-lg font-bold text-foreground">{centerValue}</span>}
              {centerLabel && <span className="text-xs text-muted-foreground">{centerLabel}</span>}
            </div>
          )}
        </div>
        
        <div className="flex-1 space-y-2">
          {data.map((item, index) => (
            <div key={index} className="flex items-center gap-2">
              <div className="w-3 h-3 rounded-sm" style={{ backgroundColor: item.color }} />
              <span className="text-sm text-muted-foreground flex-1 truncate">{item.label}</span>
              <span className="text-sm font-medium text-foreground">{((item.value / total) * 100).toFixed(0)}%</span>
            </div>
          ))}
        </div>
      </div>
    </div>
  )
}

// Mini Sparkline
interface SparklineProps {
  data: number[]
  color?: 'primary' | 'success' | 'warning' | 'destructive'
  height?: number
}

export function Sparkline({ data, color = 'primary', height = 32 }: SparklineProps) {
  const max = Math.max(...data)
  const min = Math.min(...data)
  const range = max - min || 1
  
  const colorClasses = {
    primary: 'stroke-primary',
    success: 'stroke-success',
    warning: 'stroke-warning',
    destructive: 'stroke-destructive'
  }

  const points = data.map((value, index) => {
    const x = (index / (data.length - 1)) * 100
    const y = ((max - value) / range) * 100
    return `${x},${y}`
  }).join(' ')

  return (
    <svg viewBox={`0 0 100 100`} className="w-full" style={{ height }} preserveAspectRatio="none">
      <polyline
        points={points}
        fill="none"
        className={colorClasses[color]}
        strokeWidth="3"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  )
}

// Metric Card with trend
interface MetricCardProps {
  title: string
  value: string
  change: {
    value: string
    trend: 'up' | 'down' | 'neutral'
  }
  icon?: ReactNode
  sparklineData?: number[]
}

export function MetricCard({ title, value, change, icon, sparklineData }: MetricCardProps) {
  return (
    <div className="bg-card rounded-xl border border-border p-4 hover:border-primary/30 transition-colors">
      <div className="flex items-start justify-between mb-3">
        <div className="flex-1">
          <p className="text-sm text-muted-foreground mb-1">{title}</p>
          <p className="text-2xl font-bold text-foreground">{value}</p>
        </div>
        {icon && (
          <div className="p-2 rounded-lg bg-secondary">
            {icon}
          </div>
        )}
      </div>
      
      <div className="flex items-center justify-between">
        <span className={`text-sm font-medium flex items-center gap-1 ${
          change.trend === 'up' ? 'text-success' :
          change.trend === 'down' ? 'text-destructive' :
          'text-muted-foreground'
        }`}>
          {change.trend === 'up' && (
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M5 10l7-7m0 0l7 7m-7-7v18" />
            </svg>
          )}
          {change.trend === 'down' && (
            <svg className="w-4 h-4" fill="none" stroke="currentColor" viewBox="0 0 24 24">
              <path strokeLinecap="round" strokeLinejoin="round" strokeWidth={2} d="M19 14l-7 7m0 0l-7-7m7 7V3" />
            </svg>
          )}
          {change.value}
        </span>
        
        {sparklineData && (
          <div className="w-20">
            <Sparkline 
              data={sparklineData} 
              color={change.trend === 'up' ? 'success' : change.trend === 'down' ? 'destructive' : 'primary'}
              height={24}
            />
          </div>
        )}
      </div>
    </div>
  )
}
