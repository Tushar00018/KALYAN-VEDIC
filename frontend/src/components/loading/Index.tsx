import React from 'react'
import './Loading.scss'

interface Loading {
  isForCards?: boolean
}

const Loading: React.FC<Loading> = ({ isForCards }) => {
  return (
    <>
      {isForCards ? (
        <div className="cards-loading">
          {Array.from({ length: 20 }).map((_, i) => (
            <div className="card-skeleton" key={i}>
              <div className="image shimmer" />
              <div className="content">
                <div className="line shimmer" />
                <div className="line shimmer short" />
              </div>
            </div>
          ))}
        </div>
      ) : (
        <div className="loading-container">
          <span className="spinner"></span>
          <h1 className="text">Loading...</h1>
        </div>
      )}
    </>
  )
}

export default Loading
