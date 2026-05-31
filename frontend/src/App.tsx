import React from 'react';
import { BrowserRouter as Router, Routes, Route } from 'react-router-dom';
import { Provider } from 'react-redux';
import { store } from '@/store';
import { GameLobby, GameScreen } from '@/components';

const App: React.FC = () => {
  return (
    <Provider store={store}>
      <Router>
        <Routes>
          <Route path="/" element={<GameLobby />} />
          <Route path="/game/:gameId" element={<GameScreen />} />
          <Route path="*" element={<GameLobby />} />
        </Routes>
      </Router>
    </Provider>
  );
};

export default App;
