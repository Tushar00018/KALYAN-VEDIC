import { useState } from 'react';
import './CommonFormField.scss';
import { FormData } from 'src/typing/common';

type FormKey = any;

interface CommonFormFieldProps {
    formData: Record<FormKey, FormData>;
    handleChange: (key: FormKey, value: string, isSearch?: boolean) => void;
}

const CommonFormField: React.FC<CommonFormFieldProps> = ({
    formData,
    handleChange,
}) => {

    const [isFocused, setIsFocused] = useState(false);

    const handleOptionClick = (option: string, fieldKey: string) => {
        handleChange(fieldKey, option, true);
        setIsFocused(false);
    };

    const handleNumberChange = (key: FormKey, value: string) => {
        if (value === "") {
            handleChange(key, value);
            return;
        }

        if (!isNaN(Number(value))) {
            handleChange(key, value);
        }
    };

    return (
        <div className="common-form-field">
            {(Object.keys(formData)).map((fieldKey) => {
                const {
                    key,
                    type,
                    value,
                    label,
                    isRequired,
                    error,
                    options,
                    maxLength,
                    showLabel
                } = formData[fieldKey] as any;

                if (type === 'text') {
                    return (
                        <span key={key} className={`${key}-field ${error && 'field-error'} form-fields`}>
                            <label htmlFor={key} className="field-label">
                                {label}
                                {isRequired && <span className="required">*</span>}
                            </label>

                            <input
                                id={key}
                                value={value}
                                placeholder={label}
                                onChange={(e) =>
                                    handleChange(fieldKey, e.target.value)
                                }
                                aria-label={label}
                            />

                            {!!error && (
                                <span className="error-text">{error}</span>
                            )}
                        </span>
                    );
                }

                if (type === 'number') {
                    return (
                        <span key={key} className={`${key}-field ${error && 'field-error'} form-fields`}>
                            <label htmlFor={key} className="field-label">
                                {label}
                                {isRequired && <span className="required">*</span>}
                            </label>

                            <input
                                id={key}
                                value={value}
                                placeholder={label}
                                onChange={(e) => {
                                    const value = e.target.value;
                                    if (maxLength && value.length > maxLength) return;
                                    handleNumberChange(fieldKey, e.target.value)
                                }
                                }
                                aria-label={label}
                            />

                            {!!error && (
                                <span className="error-text">{error}</span>
                            )}
                        </span>
                    );
                }

                if (type === 'select') {
                    return (
                        <span key={key} className={`${key}-field ${error && 'field-error'} form-fields`}>
                            <label htmlFor={key} className="field-label">
                                {label}
                                {isRequired && <span className="required">*</span>}
                            </label>

                            <select
                                id={key}
                                value={value}
                                onChange={(e) =>
                                    handleChange(fieldKey, e.target.value)
                                }
                                required={isRequired}
                                aria-label={label}
                            >
                                <option value="" disabled>
                                    Select {label}
                                </option>

                                {options?.map((option: string) => (
                                    <option key={option} value={option}>
                                        {option}
                                    </option>
                                ))}
                            </select>

                            {!!error && (
                                <span className="error-text">{error}</span>
                            )}
                        </span>
                    );
                }

                if (type === 'search') {
                    return (
                        <span key={fieldKey} className={`${fieldKey}-field form-fields ${error ? "field-error" : ""}`}>
                            {showLabel && (
                                <label htmlFor={fieldKey} className="field-label">
                                    {label}
                                    {isRequired && <span className="required">*</span>}
                                </label>
                            )}

                            <input
                                id={fieldKey}
                                value={value}
                                placeholder={label}
                                aria-label={label}
                                onChange={(e) => handleChange(fieldKey, e.target.value)}
                                onFocus={() => setIsFocused(true)}
                                onBlur={() => setTimeout(() => setIsFocused(false), 150)}
                            />

                            {isFocused && options?.length > 0 && (
                                <span className="search-options">
                                    {options.map((option: string, index: number) => (
                                        <span
                                            key={index}
                                            className="option"
                                            onMouseDown={() => handleOptionClick(option, fieldKey)}
                                        >
                                            {option}
                                        </span>
                                    ))}
                                </span>
                            )}
                        </span>
                    )
                }

                return null;
            })}
        </div>
    );
};

export default CommonFormField;