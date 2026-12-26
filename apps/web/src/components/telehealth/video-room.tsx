'use client';

import { useEffect, useRef, useState } from 'react';
import { Badge, Button, ContentPanel, Stack } from '@squamed/ui';

export function VideoRoom({
  roomRef,
  consentStatus = 'CAPTURED',
  onEnd,
}: {
  roomRef: string;
  consentStatus?: string;
  onEnd?: () => void;
}) {
  const localVideoRef = useRef<HTMLVideoElement | null>(null);
  const streamRef = useRef<MediaStream | null>(null);
  const [muted, setMuted] = useState(false);
  const [cameraOn, setCameraOn] = useState(true);
  const [previewActive, setPreviewActive] = useState(false);

  useEffect(() => {
    let cancelled = false;
    const mediaDevices = typeof navigator !== 'undefined' ? navigator.mediaDevices : undefined;
    if (!mediaDevices?.getUserMedia) return;
    mediaDevices
      .getUserMedia({ video: true, audio: true })
      .then((stream) => {
        if (cancelled) {
          stream.getTracks().forEach((track) => track.stop());
          return;
        }
        streamRef.current = stream;
        if (localVideoRef.current) localVideoRef.current.srcObject = stream;
        setPreviewActive(true);
      })
      .catch(() => {
        // Preview unavailable (permission denied or no device); placeholders remain.
      });
    return () => {
      cancelled = true;
      streamRef.current?.getTracks().forEach((track) => track.stop());
      streamRef.current = null;
    };
  }, []);

  function toggleMute() {
    const next = !muted;
    setMuted(next);
    streamRef.current?.getAudioTracks().forEach((track) => {
      track.enabled = !next;
    });
  }

  function toggleCamera() {
    const next = !cameraOn;
    setCameraOn(next);
    streamRef.current?.getVideoTracks().forEach((track) => {
      track.enabled = next;
    });
  }

  function endCall() {
    streamRef.current?.getTracks().forEach((track) => track.stop());
    streamRef.current = null;
    setPreviewActive(false);
    onEnd?.();
  }

  return (
    <ContentPanel>
      <Stack gap={12}>
        <div style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between', gap: 8 }}>
          <div>
            <div style={{ fontSize: 12, color: 'var(--sq-fg-muted)' }}>Room reference</div>
            <div style={{ fontWeight: 600 }}>{roomRef}</div>
          </div>
          <Badge variant={consentStatus === 'VERIFIED' ? 'success' : 'warning'}>{`Consent: ${consentStatus}`}</Badge>
        </div>

        <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(220px, 1fr))', gap: 10 }}>
          <div
            data-testid="local-video"
            style={{
              position: 'relative',
              minHeight: 180,
              borderRadius: 8,
              background: '#111827',
              color: '#f9fafb',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
              overflow: 'hidden',
            }}
          >
            <video
              ref={localVideoRef}
              autoPlay
              muted
              playsInline
              style={{ width: '100%', height: '100%', objectFit: 'cover', display: previewActive ? 'block' : 'none' }}
            />
            {!previewActive ? <span>Local video preview{cameraOn ? '' : ' (camera off)'}</span> : null}
          </div>
          <div
            data-testid="remote-video"
            style={{
              minHeight: 180,
              borderRadius: 8,
              background: '#1f2937',
              color: '#f9fafb',
              display: 'flex',
              alignItems: 'center',
              justifyContent: 'center',
            }}
          >
            <span>Waiting for remote participant...</span>
          </div>
        </div>

        <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
          <Button size="sm" variant="outline" onClick={toggleMute}>
            {muted ? 'Unmute' : 'Mute'}
          </Button>
          <Button size="sm" variant="outline" onClick={toggleCamera}>
            {cameraOn ? 'Camera off' : 'Camera on'}
          </Button>
          <Button size="sm" variant="danger" onClick={endCall}>
            End call
          </Button>
        </div>
      </Stack>
    </ContentPanel>
  );
}
