import './Dialog.scss';
import { RxCross1 } from "react-icons/rx";

interface Dialog {
    children: React.ReactNode;
    header?: string;
    footer?: string;
    open: boolean;
    onClose?: () => void;
}

const Dialog: React.FC<Dialog> = ({ children, header, footer, open, onClose }) => {
    return (
        <div className='dialog-overlay' onClick={onClose} >
            {open && <div className='dialog-container' onClick={(e) => e.stopPropagation()} >

                {header &&
                    <div className='dialog-header' >
                        <span className='header' >{header}</span>
                        {onClose && <RxCross1 onClick={onClose} />}
                    </div>}

                {children}

                {footer &&
                    <div className='dialog-footer'>
                        <button className='button' >{footer}</button>
                    </div>}
            </div>}
        </div>
    )
}

export default Dialog;