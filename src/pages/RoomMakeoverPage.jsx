import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { generateRoomMakeover } from '../api'
import './RoomMakeoverPage.css'

const MAX_IMAGE_BYTES = 10 * 1024 * 1024
const ACCEPTED_TYPES = new Set(['image/jpeg', 'image/png', 'image/webp'])

export default function RoomMakeoverPage({ embedded = false }) {
    const navigate = useNavigate()
    const fileInputRef = useRef(null)
    const [image, setImage] = useState(null)
    const [previewUrl, setPreviewUrl] = useState('')
    const [preferences, setPreferences] = useState('')
    const [result, setResult] = useState(null)
    const [comparison, setComparison] = useState(50)
    const [error, setError] = useState('')
    const [isGenerating, setIsGenerating] = useState(false)

    useEffect(() => () => {
        if (previewUrl) URL.revokeObjectURL(previewUrl)
    }, [previewUrl])

    const selectImage = file => {
        if (!file) return
        if (!ACCEPTED_TYPES.has(file.type)) {
            setError('Choose a JPG, PNG, or WebP image.')
            return
        }
        if (file.size > MAX_IMAGE_BYTES) {
            setError('Choose an image smaller than 10 MB.')
            return
        }
        setError('')
        setResult(null)
        setImage(file)
        setPreviewUrl(URL.createObjectURL(file))
    }

    const handleGenerate = async event => {
        event.preventDefault()
        if (!image || isGenerating) return
        setIsGenerating(true)
        setError('')
        try {
            const response = await generateRoomMakeover(image, preferences.trim())
            setResult({
                src: `data:${response.mimeType};base64,${response.imageData}`,
                mimeType: response.mimeType,
            })
            setComparison(50)
        } catch (requestError) {
            setError(requestError.message || 'Could not redesign this room. Please try again.')
        } finally {
            setIsGenerating(false)
        }
    }

    return (
        <section className={`room-makeover-page${embedded ? ' is-embedded' : ''}`}>
            {!embedded && (
                <header className="room-makeover-header">
                    <button type="button" className="room-makeover-back" onClick={() => navigate('/user-dashboard')}>
                        ← Dashboard
                    </button>
                    <span className="room-makeover-brand">BharatHome<span>Value</span></span>
                </header>
            )}
            <div className="room-makeover-content">
                <section className="room-makeover-intro">
                    <span className="room-makeover-eyebrow">AI ROOM MAKEOVER</span>
                    <h1>Picture a room that feels like you.</h1>
                    <p>Upload one photo. Get a fresh interior concept with coordinated colors, furniture, and decor.</p>
                </section>

                <div className="room-makeover-grid">
                    <form className="room-makeover-card room-makeover-form" onSubmit={handleGenerate}>
                        <div className="room-makeover-section-heading">
                            <span className="room-makeover-step">1</span>
                            <div>
                                <h2>Add your room photo</h2>
                                <p>Use a clear photo showing as much of the room as possible.</p>
                            </div>
                        </div>

                        <input
                            ref={fileInputRef}
                            className="room-makeover-file-input"
                            type="file"
                            accept="image/jpeg,image/png,image/webp"
                            capture="environment"
                            onChange={event => selectImage(event.target.files?.[0])}
                        />
                        <button
                            type="button"
                            className={`room-makeover-dropzone${previewUrl ? ' has-image' : ''}`}
                            onClick={() => fileInputRef.current?.click()}
                            onDragOver={event => event.preventDefault()}
                            onDrop={event => {
                                event.preventDefault()
                                selectImage(event.dataTransfer.files?.[0])
                            }}
                        >
                            {previewUrl ? (
                                <>
                                    <img src={previewUrl} alt="Your uploaded room" />
                                    <span className="room-makeover-change-photo">Choose a different photo</span>
                                </>
                            ) : (
                                <span className="room-makeover-upload-prompt">
                                    <span className="room-makeover-upload-icon" aria-hidden="true">＋</span>
                                    <strong>Choose photo or take a photo</strong>
                                    <span>JPG, PNG, or WebP · Up to 10 MB</span>
                                </span>
                            )}
                        </button>

                        <label className="room-makeover-preferences-label" htmlFor="room-preferences">
                            What would you like? <span>Optional — AI can choose for you</span>
                        </label>
                        <textarea
                            id="room-preferences"
                            value={preferences}
                            onChange={event => setPreferences(event.target.value.slice(0, 500))}
                            placeholder="For example: warm neutral colors, a cozy sofa, and a clean modern look"
                            rows={3}
                        />
                        <div className="room-makeover-char-count">{preferences.length}/500</div>

                        {error && <p className="room-makeover-error" role="alert">{error}</p>}
                        <button className="room-makeover-generate" type="submit" disabled={!image || isGenerating}>
                            {isGenerating ? (
                                <><span className="room-makeover-spinner" aria-hidden="true" /> Creating your room concept…</>
                            ) : (
                                <>✦ Redesign my room</>
                            )}
                        </button>
                        <p className="room-makeover-privacy">Your photo is sent to Gemini for image generation and is not saved to your BharatHome account.</p>
                    </form>

                    <section className="room-makeover-card room-makeover-result-card" aria-live="polite">
                        <div className="room-makeover-section-heading">
                            <span className="room-makeover-step">2</span>
                            <div>
                                <h2>Your before &amp; after</h2>
                                <p>{result ? 'Drag the slider to compare your photo with the new concept.' : 'Your redesigned room will appear here.'}</p>
                            </div>
                        </div>
                        {result && previewUrl ? (
                            <div className="room-makeover-comparison">
                                <div className="room-makeover-compare-frame">
                                    <img className="room-makeover-compare-image" src={previewUrl} alt="Before: original room" />
                                    <div className="room-makeover-after-layer" style={{ clipPath: `inset(0 ${100 - comparison}% 0 0)` }}>
                                        <img className="room-makeover-compare-image" src={result.src} alt="After: AI room redesign" />
                                    </div>
                                    <span className="room-makeover-image-label before">BEFORE</span>
                                    <span className="room-makeover-image-label after">AFTER</span>
                                    <div className="room-makeover-divider" style={{ left: `${comparison}%` }} aria-hidden="true">
                                        <span>↔</span>
                                    </div>
                                </div>
                                <label className="room-makeover-range-label" htmlFor="comparison-range">
                                    <span>Original</span>
                                    <input
                                        id="comparison-range"
                                        type="range"
                                        min="0"
                                        max="100"
                                        value={comparison}
                                        onChange={event => setComparison(Number(event.target.value))}
                                        aria-label="Compare original room with redesigned room"
                                    />
                                    <span>Redesign</span>
                                </label>
                                <a
                                    className="room-makeover-download"
                                    href={result.src}
                                    download={`bharathome-room-makeover.${result.mimeType === 'image/jpeg' ? 'jpg' : result.mimeType.split('/')[1]}`}
                                >
                                    Download redesigned image
                                </a>
                            </div>
                        ) : (
                            <div className="room-makeover-empty">
                                <div className="room-makeover-empty-art" aria-hidden="true">
                                    <span>Before</span><span>✦</span><span>After</span>
                                </div>
                                <strong>A room that feels new, made from your photo</strong>
                                <p>We’ll keep the room’s layout recognizable while imagining a fresh color palette and furnishings.</p>
                            </div>
                        )}
                    </section>
                </div>

                <p className="room-makeover-disclaimer">AI-generated concept for inspiration only. Colors, furniture scale, and room details may differ from real-world results.</p>
            </div>
        </section>
    )
}
