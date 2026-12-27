/**
 * Draws the speed samples as two lines on a canvas. Drawn once when shown, never animated,
 * so it costs nothing while the test runs.
 */
export function drawSpeedChart(canvas, { download = [], upload = [] }) {
  const styles = getComputedStyle(canvas);
  const ratio = window.devicePixelRatio || 1;
  const width = canvas.clientWidth;
  const height = canvas.clientHeight;
  canvas.width = Math.round(width * ratio);
  canvas.height = Math.round(height * ratio);

  const context = canvas.getContext('2d');
  context.setTransform(ratio, 0, 0, ratio, 0, 0);
  context.clearRect(0, 0, width, height);

  const padding = 6;
  const peak = Math.max(1, ...download.map((s) => s.mbps), ...upload.map((s) => s.mbps));
  const longest = Math.max(1, download.length, upload.length) - 1 || 1;

  context.strokeStyle = styles.getPropertyValue('--border');
  context.lineWidth = 1;
  context.beginPath();
  context.moveTo(0, height - padding);
  context.lineTo(width, height - padding);
  context.stroke();

  const line = (samples, color, lineWidth) => {
    if (samples.length < 2) return;
    context.strokeStyle = color;
    context.lineWidth = lineWidth;
    context.lineJoin = 'round';
    context.beginPath();
    samples.forEach((sample, index) => {
      const x = (index / longest) * width;
      const y = height - padding - (sample.mbps / peak) * (height - padding * 2);
      if (index === 0) context.moveTo(x, y);
      else context.lineTo(x, y);
    });
    context.stroke();
  };

  line(upload, styles.getPropertyValue('--chart-upload'), 2);
  line(download, styles.getPropertyValue('--accent'), 2.5);
}
