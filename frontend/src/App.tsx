import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { Navbar } from './components/Navbar';
import { DashboardPage } from './pages/DashboardPage';
import { UploadPage } from './pages/UploadPage';
import { ProcessingPage } from './pages/ProcessingPage';
import { StudyPackPage } from './pages/StudyPackPage';
import { QuizPage } from './pages/QuizPage';

export function App() {
  return (
    <BrowserRouter>
      <a href="#main-content" className="skip-link">
        Skip to main content
      </a>
      <Navbar />
      <main id="main-content" className="container">
        <Routes>
          <Route path="/" element={<Navigate to="/dashboard" replace />} />
          <Route path="/dashboard" element={<DashboardPage />} />
          <Route path="/upload" element={<UploadPage />} />
          <Route path="/jobs/:jobId" element={<ProcessingPage />} />
          <Route path="/lectures/:id" element={<StudyPackPage />} />
          <Route path="/lectures/:id/quiz" element={<QuizPage />} />
        </Routes>
      </main>
    </BrowserRouter>
  );
}

export default App;
