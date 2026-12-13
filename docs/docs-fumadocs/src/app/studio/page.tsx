import { StudioApp } from '@/studio/StudioApp';

import intentData from '../../../../docs-data/intent.json';

export default function StudioPage() {
  return (
    <div className="studio-app">
      <StudioApp initialIntentDoc={intentData} />
    </div>
  );
}
