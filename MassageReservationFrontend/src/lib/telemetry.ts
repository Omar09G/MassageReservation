import { WebTracerProvider } from '@opentelemetry/sdk-trace-web'
import { BatchSpanProcessor } from '@opentelemetry/sdk-trace-base'
import {
  ParentBasedSampler,
  TraceIdRatioBasedSampler,
} from '@opentelemetry/sdk-trace-base'
import { OTLPTraceExporter } from '@opentelemetry/exporter-trace-otlp-http'
import { FetchInstrumentation } from '@opentelemetry/instrumentation-fetch'
import { XMLHttpRequestInstrumentation } from '@opentelemetry/instrumentation-xml-http-request'
import { DocumentLoadInstrumentation } from '@opentelemetry/instrumentation-document-load'
import { ZoneContextManager } from '@opentelemetry/context-zone'
import { resourceFromAttributes } from '@opentelemetry/resources'
import {
  ATTR_SERVICE_NAME,
  ATTR_SERVICE_VERSION,
} from '@opentelemetry/semantic-conventions'
import { W3CTraceContextPropagator } from '@opentelemetry/core'
import { registerInstrumentations } from '@opentelemetry/instrumentation'

const SERVICE_NAME =
  (import.meta.env.VITE_OTEL_SERVICE_NAME as string | undefined) ??
  'massage-reservation-frontend'
const ENDPOINT =
  (import.meta.env.VITE_OTEL_EXPORTER_OTLP_ENDPOINT as string | undefined) ??
  'http://localhost:4318'
const SAMPLING_PROBABILITY = Number(
  import.meta.env.VITE_OTEL_SAMPLING_PROBABILITY ?? 1.0,
)

let initialized = false

/**
 * Inicializa el SDK de OpenTelemetry en el navegador (idempotente).
 * Se llama una sola vez desde main.tsx antes de montar React.
 * - Instrumenta fetch/XHR para propagar traceparent a la API.
 * - Instrumenta la carga del documento (web vitals).
 * - Exporta trazas por OTLP/HTTP al OpenTelemetry Collector (4318).
 */
export function initTelemetry(): void {
  if (initialized) return
  initialized = true

  if (typeof window === 'undefined') return

  const exporter = new OTLPTraceExporter({
    url: `${ENDPOINT}/v1/traces`,
  })

  const provider = new WebTracerProvider({
    resource: resourceFromAttributes({
      [ATTR_SERVICE_NAME]: SERVICE_NAME,
      [ATTR_SERVICE_VERSION]:
        (import.meta.env.VITE_APP_VERSION as string | undefined) ?? '1.0.0',
    }),
    // ParentBased: si viene un traceparent del backend/front, hereda su decisión;
    // si es un root span, aplica el ratio configurado.
    sampler: new ParentBasedSampler({
      root: new TraceIdRatioBasedSampler(SAMPLING_PROBABILITY),
    }),
    spanProcessors: [
      new BatchSpanProcessor(exporter, {
        maxQueueSize: 1024,
        maxExportBatchSize: 256,
        scheduledDelayMillis: 1000,
        exportTimeoutMillis: 30000,
      }),
    ],
  })

  provider.register({
    contextManager: new ZoneContextManager(),
    propagator: new W3CTraceContextPropagator(),
  })

  registerInstrumentations({
    tracerProvider: provider,
    instrumentations: [
      new DocumentLoadInstrumentation(),
      new FetchInstrumentation({
        propagateTraceHeaderCorsUrls: /.*/,
        clearTimingResources: true,
      }),
      new XMLHttpRequestInstrumentation({
        propagateTraceHeaderCorsUrls: /.*/,
      }),
    ],
  })
}