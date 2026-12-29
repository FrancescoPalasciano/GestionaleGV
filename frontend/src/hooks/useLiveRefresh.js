import { useEffect, useRef } from 'react'
import { OUTBOX_SYNCED_EVENT } from '../services/api.js'

/**
 * Aggiorna i dati a intervalli regolari e subito quando si torna sulla pagina (tablet riacceso, cambio scheda)
 * o quando le operazioni in sospeso sono state inviate. A pagina nascosta non fa richieste.
 */
export default function useLiveRefresh(refresh, intervalMs, enabled = true) {
  const refreshRef = useRef(refresh)
  useEffect(() => {
    refreshRef.current = refresh
  })

  useEffect(() => {
    if (!enabled) return undefined
    let lastRun = 0
    const run = () => {
      // Tornando sulla pagina arrivano insieme "focus" e "visibilitychange": basta un aggiornamento
      if (document.hidden || Date.now() - lastRun < 500) return
      lastRun = Date.now()
      refreshRef.current()
    }
    const runNow = () => {
      lastRun = 0
      run()
    }
    const interval = setInterval(run, intervalMs)
    document.addEventListener('visibilitychange', run)
    window.addEventListener('focus', run)
    window.addEventListener(OUTBOX_SYNCED_EVENT, runNow)
    return () => {
      clearInterval(interval)
      document.removeEventListener('visibilitychange', run)
      window.removeEventListener('focus', run)
      window.removeEventListener(OUTBOX_SYNCED_EVENT, runNow)
    }
  }, [intervalMs, enabled])
}
