import React, { useState, useEffect } from 'react';
// Theme toggler
function ThemeToggle({ sidebarOpen }) {
  const [theme, setTheme] = useState(() => localStorage.getItem('theme') || 'light');

  useEffect(() => {
    document.body.classList.remove('light', 'dark');
    document.body.classList.add(theme);
    localStorage.setItem('theme', theme);
  }, [theme]);

  return (
    <button
      onClick={() => setTheme(t => t === 'light' ? 'dark' : 'light')}
      style={{
        background: theme === 'dark' ? '#222' : '#fff',
        color: theme === 'dark' ? '#fff' : '#222',
        border: '1.5px solid #bbb',
        borderRadius: '50%',
        width: 40,
        height: 40,
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        fontSize: 20,
        boxShadow: '0 2px 8px rgba(0,0,0,0.08)',
        cursor: 'pointer',
        transition: 'all 0.2s',
      }}
      title={theme === 'dark' ? 'Switch to light mode' : 'Switch to dark mode'}
    >
      {theme === 'dark' ? '🌙' : '☀️'}
    </button>
  );
}
import BrickLibraryPanel from './components/BrickLibraryPanel';
import JobMonitor from './components/JobMonitor';
import JobDetails from './components/JobDetails';
import PipelineBuilder from './components/PipelineBuilder';
import PipelineLibrary from './components/PipelineLibrary';
import { fetchPipelines, fetchBricks, createPipeline, deletePipeline } from './api/client';
import CreatePipelineDialog from './components/CreatePipelineDialog';


function App() {
  // Read initial tab from localStorage, default to 'builder'
  const getInitialTab = () => {
    try {
      return localStorage.getItem('activeTab') || 'builder';
    } catch {
      return 'builder';
    }
  };
  const [activeTab, setActiveTab] = useState(getInitialTab());
  const [sidebarOpen, setSidebarOpen] = useState(false);
  const [bricks, setBricks] = useState([]);
  const [brickPage, setBrickPage] = useState(1);
  const [brickTotalPages, setBrickTotalPages] = useState(1);
  const [pipelines, setPipelines] = useState([]);
  const [page, setPage] = useState(1);
  const [totalPages, setTotalPages] = useState(1);
  const [selectedPipelineId, setSelectedPipelineId] = useState(null);
  const [refreshTrigger, setRefreshTrigger] = useState(0);
  // PipelineBuilder state lifted up
  // Job details state
  const [jobDetailsId, setJobDetailsId] = useState(null);
  const [nodes, setNodes] = useState([]);
  const [edges, setEdges] = useState([]);
  const [pipelineName, setPipelineName] = useState('Untitled Pipeline');
  const [currentPipelineId, setCurrentPipelineId] = useState(null);
  const [selectedNode, setSelectedNode] = useState(null);
  const [nodeConfigOverride, setNodeConfigOverride] = useState('');
  const [jobMode, setJobMode] = useState('BATCH');
  const [executing, setExecuting] = useState(false);
  const [lastJob, setLastJob] = useState(null);
  const [rightTab, setRightTab] = useState('create');
  const [showConfigPanel, setShowConfigPanel] = useState(false);
  const [configPanelNode, setConfigPanelNode] = useState(null);
  const [configFields, setConfigFields] = useState([]);
  const [pipelineToDelete, setPipelineToDelete] = useState(null);
  const [showDeleteConfirm, setShowDeleteConfirm] = useState(false);
  const [showCreateDialog, setShowCreateDialog] = useState(false);

  const loadBricks = async (pageNum = brickPage) => {
    try {
      const data = await fetchBricks(pageNum, 10);
      setBricks(data.content || []);
      setBrickTotalPages(data.totalPages || 1);
      setBrickPage((data.number || 0) + 1);
    } catch (err) {
      console.error('Failed to load bricks', err);
    }
  };

  const loadPipelines = async (pageNum = page) => {
    try {
      const data = await fetchPipelines(pageNum, 10);
      setPipelines(data.content || []);
      setTotalPages(data.totalPages || 1);
      setPage((data.number || 0) + 1);
    } catch (err) {
      console.error('Failed to load pipelines', err);
    }
  };

  useEffect(() => {
    loadBricks(brickPage);
    loadPipelines(page);
    // No polling for jobs overview or jobs by status here
  }, [refreshTrigger, page, brickPage]);

  // Persist activeTab to localStorage
  useEffect(() => {
    try {
      localStorage.setItem('activeTab', activeTab);
    } catch {}
  }, [activeTab]);

  const refreshAll = () => setRefreshTrigger(prev => prev + 1);

  const handleCreatePipeline = async (name) => {
    try {
      await createPipeline({ name });
      setShowCreateDialog(false);
      refreshAll();
    } catch (err) {
      alert('Failed to create pipeline');
    }
  };

  return (
    <div className="min-h-screen flex flex-row">
      {/* Sidebar */}
      <div className={`sidebar-panel${sidebarOpen ? ' open' : ''}`} style={{ width: sidebarOpen ? 210 : 56, transition: 'width 0.2s', minHeight: '100vh', zIndex: 20, position: 'relative', display: 'flex', flexDirection: 'column' }}>
        {/* Hamburger button */}
        <button
          onClick={() => setSidebarOpen(open => !open)}
          style={{ background: 'none', border: 'none', width: 48, height: 48, margin: 4, display: 'flex', alignItems: 'center', justifyContent: 'center', cursor: 'pointer' }}
          title="Open Navigation"
        >
          <div style={{ width: 28, height: 28, display: 'flex', flexDirection: 'column', justifyContent: 'center', gap: 5 }}>
            <span className="hamburger-bar"></span>
            <span className="hamburger-bar"></span>
            <span className="hamburger-bar"></span>
          </div>
        </button>
        {/* Sidebar labels */}
        {sidebarOpen && (
          <nav className="sidebar-nav">
            <button
              className={`sidebar-btn${activeTab === 'builder' ? ' active' : ''}`}
              onClick={() => { setActiveTab('builder'); setSidebarOpen(false); }}
            >🧩 Pipeline Builder</button>
            <button
              className={`sidebar-btn${activeTab === 'pipelines' ? ' active' : ''}`}
              onClick={() => { setActiveTab('pipelines'); setSidebarOpen(false); }}
            >🗂️ Pipeline Library</button>
            <button
              className={`sidebar-btn${activeTab === 'bricks' ? ' active' : ''}`}
              onClick={() => { setActiveTab('bricks'); setSidebarOpen(false); }}
            >📦 Connector Library</button>
            <button
              className={`sidebar-btn${activeTab === 'jobs' ? ' active' : ''}`}
              onClick={() => { setActiveTab('jobs'); setSidebarOpen(false); }}
            >📊 Job Monitor</button>
          </nav>
        )}
        <div style={{ marginTop: 'auto', paddingBottom: 24, paddingLeft: 8, display: 'flex', justifyContent: 'flex-start', width: '100%' }}>
          <ThemeToggle sidebarOpen={sidebarOpen} />
        </div>
      </div>
      {/* Main content */}
      <div className="flex-1 p-4" style={{ minHeight: '100vh' }}>
        {/* Always mount PipelineBuilder, hide with CSS if not active */}
        <div style={{ display: activeTab === 'builder' ? 'block' : 'none', height: '100%' }}>
          <PipelineBuilder
            bricks={bricks}
            pipelines={pipelines}
            refreshBricks={loadBricks}
            selectedPipelineId={selectedPipelineId}
            onPipelineSaved={refreshAll}
            onSelectPipeline={id => setSelectedPipelineId(id)}
            // Pass lifted state and setters
            nodes={nodes} setNodes={setNodes}
            edges={edges} setEdges={setEdges}
            pipelineName={pipelineName} setPipelineName={setPipelineName}
            currentPipelineId={currentPipelineId} setCurrentPipelineId={setCurrentPipelineId}
            selectedNode={selectedNode} setSelectedNode={setSelectedNode}
            nodeConfigOverride={nodeConfigOverride} setNodeConfigOverride={setNodeConfigOverride}
            jobMode={jobMode} setJobMode={setJobMode}
            executing={executing} setExecuting={setExecuting}
            lastJob={lastJob} setLastJob={setLastJob}
            rightTab={rightTab} setRightTab={setRightTab}
            showConfigPanel={showConfigPanel} setShowConfigPanel={setShowConfigPanel}
            configPanelNode={configPanelNode} setConfigPanelNode={setConfigPanelNode}
            configFields={configFields} setConfigFields={setConfigFields}
            pipelineToDelete={pipelineToDelete} setPipelineToDelete={setPipelineToDelete}
            showDeleteConfirm={showDeleteConfirm} setShowDeleteConfirm={setShowDeleteConfirm}
            // New: handler to show job details
            onShowJobDetails={jobId => {
              setJobDetailsId(jobId);
              setActiveTab('jobs');
            }}
          />
        </div>
        {/* Pipeline Library tab */}
        <div style={{ display: activeTab === 'pipelines' ? 'block' : 'none', height: '100%' }}>
          <PipelineLibrary
            pipelines={pipelines}
            page={page}
            totalPages={totalPages}
            onPageChange={newPage => {
              if (newPage >= 1 && newPage <= totalPages) setPage(newPage);
            }}
            selectedPipelineId={selectedPipelineId}
            onCreate={() => setShowCreateDialog(true)}
            onSelect={id => setSelectedPipelineId(id)}
            onDelete={async id => {
              try {
                await deletePipeline(id);
                refreshAll();
              } catch (err) {
                alert('Failed to delete pipeline');
              }
            }}
            onDoubleSelect={id => {
              setSelectedPipelineId(null);
              setTimeout(() => {
                setSelectedPipelineId(id);
                setActiveTab('builder');
              }, 0);
            }}
          />
        </div>
        <CreatePipelineDialog
          open={showCreateDialog}
          onClose={() => setShowCreateDialog(false)}
          onCreate={handleCreatePipeline}
        />
        {/* Connector Library tab */}
        <div style={{ display: activeTab === 'bricks' ? 'block' : 'none', height: '100%' }}>
          <BrickLibraryPanel
            bricks={bricks}
            page={brickPage}
            totalPages={brickTotalPages}
            onPageChange={newPage => {
              if (newPage >= 1 && newPage <= brickTotalPages) setBrickPage(newPage);
            }}
            onRefresh={async (id, action) => {
              if (action === 'delete' && id) {
                try {
                  const { deleteBrick } = await import('./api/client');
                  await deleteBrick(id);
                  refreshAll();
                } catch (err) {
                  alert('Failed to delete brick');
                }
              } else {
                refreshAll();
              }
            }}
          />
        </div>
        {/* Job Monitor tab - only mount when active */}
        {activeTab === 'jobs' && !jobDetailsId && (
          <React.Suspense fallback={<div>Loading Job Monitor...</div>}>
            <JobMonitor onJobDetails={id => setJobDetailsId(id)} />
          </React.Suspense>
        )}
        {/* Job Details full screen */}
        {activeTab === 'jobs' && jobDetailsId && (
          <JobDetails jobId={jobDetailsId} onBack={() => setJobDetailsId(null)} />
        )}
      </div>
    </div>
  );
}

export default App;
