import React, { useState } from 'react';
import { fetchBrickById } from '../api/client';
import { FaPlus, FaTrash } from 'react-icons/fa';
import BrickManager from './BrickManager';
import './BrickLibraryPanel.css';

export default function BrickLibraryPanel({ bricks, onRefresh, page = 1, totalPages = 1, onPageChange }) {
  const [showConfig, setShowConfig] = useState(false);
  const [editBrick, setEditBrick] = useState(null);
  const [deleteId, setDeleteId] = useState(null);
  const [confirmOpen, setConfirmOpen] = useState(false);
  const [selectedBrickId, setSelectedBrickId] = useState(null);

  const handleAdd = () => {
    setShowConfig(false); // Close any open panel first
    setTimeout(() => {
      setEditBrick(null);
      setShowConfig(true);
    }, 0);
  };


  // Open connector details for editing pipeline (double click)
  const handleEdit = async (brick) => {
    try {
      setShowConfig(false);
      // Fetch full details from backend (port 8081)
      const details = await fetchBrickById(brick.id);
      setTimeout(() => {
        setEditBrick(details);
        setShowConfig(true);
      }, 0);
    } catch (err) {
      alert('Failed to fetch connector details');
    }
  };

  const handleDelete = (id) => {
    setDeleteId(id);
    setConfirmOpen(true);
  };

  const confirmDelete = async () => {
    if (deleteId && window.confirm) {
      // Use BrickManager's delete logic or lift it up if needed
      // For now, just call onRefresh after deletion
      setConfirmOpen(false);
      setDeleteId(null);
      await onRefresh(deleteId, 'delete');
    }
  };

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
    <div className="brick-panel-container">
      <div className="brick-panel-header" style={{ display: 'flex', alignItems: 'center', justifyContent: 'space-between' }}>
        <span className="brick-panel-title">Connectors Library</span>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
          <button
            type="button"
            className="brick-panel-doc-btn"
            title="Source Connector Docs"
            onClick={() => window.open('https://seatunnel.apache.org/docs/2.3.12/connector-v2/source', '_blank')}
          >
            Source Doc
          </button>
          <button
            type="button"
            className="brick-panel-doc-btn"
            title="Sink Connector Docs"
            onClick={() => window.open('https://seatunnel.apache.org/docs/2.3.12/connector-v2/sink', '_blank')}
          >
            Sink Doc
          </button>
          <button
            type="button"
            className="brick-panel-doc-btn"
            title="Transform Connector Docs"
            onClick={() => window.open('https://seatunnel.apache.org/docs/2.3.12/transform-v2', '_blank')}
          >
            Transform Doc
          </button>
          <button className="brick-panel-plus" title="Add Connector" onClick={handleAdd}>
            <FaPlus />
          </button>
        </div>
      </div>
      <div className="brick-panel-scroll">
        {bricks.map(brick => (
          <div
            className={`brick-thumbnail ${selectedBrickId === brick.id ? 'selected' : ''}`}
            key={brick.id}
            onClick={e => {
              if (e.target.closest('.brick-delete-icon')) return;
              setSelectedBrickId(brick.id);
            }}
            onDoubleClick={async e => {
              if (e.target.closest('.brick-delete-icon')) return;
              await handleEdit(brick);
            }}
          >
            <button
              className="brick-delete-icon"
              title="Delete Brick"
              onClick={e => {
                e.stopPropagation();
                handleDelete(brick.id);
              }}
            >   
              <FaTrash />
            </button>
            <div className="brick-thumbnail-title">{brick.name}</div>
            <div className="brick-thumbnail-type">{brick.pluginType}</div>
            <div className="brick-thumbnail-connector">
              {brick.config?.plugin_name ? `Connector: ${brick.config.plugin_name}` : ''}
            </div>
            <div className="brick-thumbnail-date">
              <span>Created: {formatDate(brick.createdOn)}</span>
            </div>
            <div className="brick-thumbnail-date">
              <span>Updated: {formatDate(brick.updatedOn)}</span>
            </div>
          </div>
        ))}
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

      {showConfig && (
        <div className="brick-panel-modal">
          <div className="brick-panel-modal-content">
            <button className="brick-panel-close" onClick={() => setShowConfig(false)}>&times;</button>
            <BrickManager
              bricks={bricks}
              onRefresh={onRefresh}
              editBrick={editBrick}
              onClose={() => setShowConfig(false)}
            />
          </div>
        </div>
      )}
      {confirmOpen && (
        <div className="brick-panel-modal">
          <div className="brick-panel-confirm-content brick-panel-confirm-modal">
            <div style={{ fontSize: 18, marginBottom: 12 }}>Are you sure you want to delete this brick?</div>
            <div className="brick-panel-confirm-buttons">
              <button className="brick-panel-confirm-btn" onClick={confirmDelete}>Delete</button>
              <button className="brick-panel-confirm-btn cancel" onClick={() => setConfirmOpen(false)}>Cancel</button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
