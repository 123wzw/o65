import type { ReplayData, ReplayEvent, ReplayKeyFrame, ReplayMarker, MarkerType } from '@/types';

export class ReplayService {
  private static instance: ReplayService;
  private currentReplay: ReplayData | null = null;
  private keyFrameInterval = 10000;

  private constructor() {}

  static getInstance(): ReplayService {
    if (!ReplayService.instance) {
      ReplayService.instance = new ReplayService();
    }
    return ReplayService.instance;
  }

  loadReplay(replayData: ReplayData): void {
    this.currentReplay = replayData;
    this.generateKeyFrames();
    this.generateMarkers();
  }

  unloadReplay(): void {
    this.currentReplay = null;
  }

  getCurrentReplay(): ReplayData | null {
    return this.currentReplay;
  }

  getEventsInTimeRange(startTime: number, endTime: number): ReplayEvent[] {
    if (!this.currentReplay) return [];
    
    return this.currentReplay.events.filter(
      event => event.playbackTime >= startTime && event.playbackTime <= endTime
    );
  }

  getEventsAtTime(time: number): ReplayEvent[] {
    if (!this.currentReplay) return [];
    
    return this.currentReplay.events.filter(event => {
      const tolerance = 50;
      return Math.abs(event.playbackTime - time) <= tolerance;
    });
  }

  static async loadReplay(replayId: string): Promise<ReplayData> {
    return new Promise((resolve) => {
      setTimeout(() => {
        resolve({
          id: replayId,
          gameId: replayId,
          gameName: '回放',
          mapId: 'map-001',
          startTime: Date.now() - 3600000,
          endTime: Date.now(),
          duration: 3600000,
          players: [],
          events: [],
          keyFrames: [],
          activeMarkers: [],
          initialState: null,
          metadata: {
            totalTurns: 10,
            totalUnitsDestroyed: 5,
            totalDamageDealt: 1000,
            objectivesCaptured: 3,
          },
        });
      }, 500);
    });
  }

  static exportReplay(): string {
    const instance = ReplayService.getInstance();
    return JSON.stringify(instance.currentReplay);
  }

  getNearestKeyFrame(time: number): ReplayKeyFrame | null {
    if (!this.currentReplay || this.currentReplay.keyFrames.length === 0) return null;
    
    let nearest = this.currentReplay.keyFrames[0];
    let minDiff = Math.abs(nearest.timestamp - time);
    
    for (const keyFrame of this.currentReplay.keyFrames) {
      const diff = Math.abs(keyFrame.timestamp - time);
      if (diff < minDiff) {
        minDiff = diff;
        nearest = keyFrame;
      }
    }
    
    return nearest;
  }

  getMarkers(): ReplayMarker[] {
    return this.currentReplay?.activeMarkers || [];
  }

  getMarkersByType(type: MarkerType): ReplayMarker[] {
    return this.getMarkers().filter(m => m.type === type);
  }

  getEventsByType(eventType: string): ReplayEvent[] {
    if (!this.currentReplay) return [];
    return this.currentReplay.events.filter(e => e.type === eventType);
  }

  getDuration(): number {
    return this.currentReplay?.duration || 0;
  }

  getTotalTurns(): number {
    return this.currentReplay?.metadata?.totalTurns || 0;
  }

  getPlayerName(playerId: string): string | null {
    const player = this.currentReplay?.players.find(p => p.id === playerId);
    return player?.name || null;
  }

  getWinner(): string | null {
    const winner = this.currentReplay?.players.find(p => p.isWinner);
    return winner?.name || null;
  }

  private generateKeyFrames(): void {
    if (!this.currentReplay) return;
    
    const keyFrames: ReplayKeyFrame[] = [];
    const { events, duration } = this.currentReplay;
    
    for (let time = 0; time <= duration; time += this.keyFrameInterval) {
      const eventIndex = this.findEventIndexAtTime(events, time);
      keyFrames.push({
        id: `kf_${time}`,
        timestamp: time,
        eventIndex,
        description: `关键帧 ${Math.round(time / 1000)}秒`,
        state: this.extractStateAtEventIndex(events, eventIndex),
      });
    }
    
    this.currentReplay.keyFrames = keyFrames;
  }

  private generateMarkers(): void {
    if (!this.currentReplay) return;
    
    const markers: ReplayMarker[] = [];
    const { events } = this.currentReplay;
    
    events.forEach((event, index) => {
      const markerType = this.getMarkerTypeForEvent(event.type);
      if (markerType) {
        markers.push({
          id: `marker-${index}`,
          type: markerType,
          timestamp: event.playbackTime,
          label: this.getMarkerLabel(event),
          eventIndex: index,
        });
      }
    });
    
    this.currentReplay.activeMarkers = markers;
  }

  private findEventIndexAtTime(events: ReplayEvent[], time: number): number {
    let low = 0;
    let high = events.length - 1;
    let result = 0;
    
    while (low <= high) {
      const mid = Math.floor((low + high) / 2);
      if (events[mid].playbackTime <= time) {
        result = mid;
        low = mid + 1;
      } else {
        high = mid - 1;
      }
    }
    
    return result;
  }

  private extractStateAtEventIndex(events: ReplayEvent[], index: number): unknown {
    const stateChanges: Record<string, unknown> = {};
    
    for (let i = 0; i <= index; i++) {
      const event = events[i];
      if (event.data) {
        Object.assign(stateChanges, event.data);
      }
    }
    
    return stateChanges;
  }

  private getMarkerTypeForEvent(eventType: string): MarkerType | null {
    const mapping: Record<string, MarkerType> = {
      unit_attacked: 'battle',
      unit_damaged: 'battle',
      unit_destroyed: 'destruction',
      turn_started: 'turn_change',
      turn_ended: 'turn_change',
      game_started: 'important',
      game_ended: 'important',
    };
    return mapping[eventType] || null;
  }

  private getMarkerLabel(event: ReplayEvent): string {
    const labels: Record<string, string> = {
      unit_attacked: '战斗发生',
      unit_damaged: '单位受伤',
      unit_destroyed: '单位被摧毁',
      turn_started: `第${event.turn}回合开始`,
      turn_ended: `第${event.turn}回合结束`,
      game_started: '游戏开始',
      game_ended: '游戏结束',
    };
    return labels[event.type] || event.type;
  }

  exportReplay(): string | null {
    if (!this.currentReplay) return null;
    return JSON.stringify(this.currentReplay, null, 2);
  }

  static importReplay(jsonString: string): ReplayData | null {
    try {
      return JSON.parse(jsonString) as ReplayData;
    } catch (error) {
      console.error('Failed to import replay:', error);
      return null;
    }
  }
}
