import React from 'react';
import { FaPlus, FaTrash } from 'react-icons/fa';
import './BrickLibraryPanel.css';
import ConfirmDeleteDialog from './ConfirmDeleteDialog';

export default function PipelineLibrary({
  pipelines = [],
  onCreate,
  onSelect,
  onDelete,
  selectedPipelineId,
  onDoubleSelect,
  page = 1,
  totalPages = 1,
  onPageChange
}) {
  const [deleteDialogOpen, setDeleteDialogOpen] = React.useState(false);
  const [pipelineToDelete, setPipelineToDelete] = React.useState(null);

  const formatDate = (dateString) => {
    if (!dateString) return '-';
    try {
      return new Date(dateString).toLocaleString(undefined, {
        year: 'numeric',
        month: 'numeric',
        day: 'numeric',
        hour: 'numeric',
        minute: 'numeric',
        second: 'numeric',
        hour12: true
      });
    } catch (e) {
      return dateString;
    }
  };

  return (
    <>
      <div className="brick-panel-container">
        <div className="brick-panel-header" style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
          <span className="brick-panel-title">Pipelines Library</span>
          <button className="brick-panel-plus" title="Add Pipeline" onClick={onCreate}>
            <FaPlus />
          </button>
        </div>
        <div className="brick-panel-scroll">
          {pipelines && pipelines.length > 0 ? (
            pipelines.map(pipeline => (
              <div
                className={`brick-thumbnail ${selectedPipelineId === pipeline.id ? 'selected' : ''}`}
                key={pipeline.id}
                onClick={e => {
                  if (e.target.closest('.brick-delete-icon')) return;
                  onSelect?.(pipeline.id);
                }}
                onDoubleClick={e => {
                  if (e.target.closest('.brick-delete-icon')) return;
                  onSelect?.(pipeline.id);
                  onDoubleSelect?.(pipeline.id);
                }}
              >
                <button
                  className="brick-delete-icon"
                  title="Delete Pipeline"
                  onClick={e => {
                    e.stopPropagation();
                    setPipelineToDelete(pipeline);
                    setDeleteDialogOpen(true);
                  }}
                >
                  <FaTrash />
                </button>
                <div className="brick-thumbnail-title">{pipeline.name}</div>
                <div className="brick-thumbnail-date">
                  <span>Created: {formatDate(pipeline.createdOn)}</span>
                </div>
                <div className="brick-thumbnail-date">
                  <span>Updated: {formatDate(pipeline.updatedOn)}</span>
                </div>
              </div>
            ))
          ) : (
            <div className="text-gray-400 text-sm" style={{ margin: '0 auto' }}>No pipelines available.</div>
          )}
        </div>
        {/* Pagination controls */}
        <div className="brick-panel-pagination">
          <button
            className="brick-panel-page-btn"
            onClick={() => onPageChange && onPageChange(page - 1)}
            disabled={page === 1}
          >Prev</button>
          <span className="brick-panel-page-text">Page {page} of {totalPages || 1}</span>
          <button
            className="brick-panel-page-btn"
            onClick={() => onPageChange && onPageChange(page + 1)}
            disabled={page === totalPages || totalPages === 0}
          >Next</button>
        </div>
        </div>
      <ConfirmDeleteDialog
        open={deleteDialogOpen}
        pipelineName={pipelineToDelete?.name}
        onClose={() => { setDeleteDialogOpen(false); setPipelineToDelete(null); }}
        onConfirm={() => {
          onDelete?.(pipelineToDelete.id);
          setDeleteDialogOpen(false);
          setPipelineToDelete(null);
        }}
      />
    </>
  );
}
