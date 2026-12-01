import { useEffect, useState } from 'react';
import { Link, useLocation } from 'react-router-dom';
import { BookOpen, Upload, LayoutDashboard } from 'lucide-react';

export function Navbar() {
  const location = useLocation();
  const [fontSize, setFontSize] = useState<'normal' | 'large' | 'xlarge'>('normal');
  const [highContrast, setHighContrast] = useState(false);
  const [dyslexiaFont, setDyslexiaFont] = useState(false);

  useEffect(() => {
    const root = document.documentElement;
    root.classList.remove('font-large', 'font-xlarge');
    if (fontSize === 'large') root.classList.add('font-large');
    if (fontSize === 'xlarge') root.classList.add('font-xlarge');
  }, [fontSize]);

  useEffect(() => {
    document.documentElement.classList.toggle('high-contrast', highContrast);
  }, [highContrast]);

  useEffect(() => {
    document.documentElement.classList.toggle('dyslexia-font', dyslexiaFont);
  }, [dyslexiaFont]);

  const cycleFontSize = () => {
    setFontSize((prev) => (prev === 'normal' ? 'large' : prev === 'large' ? 'xlarge' : 'normal'));
  };

  return (
    <header className="navbar">
      <div className="navbar-inner">
        <Link to="/dashboard" className="nav-brand">
          <BookOpen size={22} aria-hidden="true" />
          <span>StudyPack</span>
        </Link>

        <nav className="nav-links" aria-label="Main navigation">
          <Link
            to="/dashboard"
            className={`nav-link ${location.pathname === '/dashboard' ? 'active' : ''}`}
          >
            <LayoutDashboard size={16} style={{ verticalAlign: 'text-bottom', marginRight: 4 }} aria-hidden="true" />
            Dashboard
          </Link>
          <Link
            to="/upload"
            className={`nav-link ${location.pathname === '/upload' ? 'active' : ''}`}
          >
            <Upload size={16} style={{ verticalAlign: 'text-bottom', marginRight: 4 }} aria-hidden="true" />
            Upload
          </Link>
        </nav>

        <div className="a11y-toolbar" role="group" aria-label="Accessibility controls">
          <button
            type="button"
            className="a11y-btn"
            onClick={cycleFontSize}
            aria-label={`Text size: ${fontSize}. Click to cycle`}
          >
            Text: {fontSize === 'normal' ? '1x' : fontSize === 'large' ? '1.15x' : '1.3x'}
          </button>
          <button
            type="button"
            className="a11y-btn"
            aria-pressed={highContrast}
            onClick={() => setHighContrast((v) => !v)}
          >
            High Contrast
          </button>
          <button
            type="button"
            className="a11y-btn"
            aria-pressed={dyslexiaFont}
            onClick={() => setDyslexiaFont((v) => !v)}
          >
            Dyslexia Font
          </button>
        </div>
      </div>
    </header>
  );
}
